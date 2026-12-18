import { isRecord } from '../http/request'
import { useAuthStore } from '../stores/useAuthStore'
import type { SocketFrame } from '../protocol/types'

const RECONNECT_DELAY = 2000
const HEARTBEAT_INTERVAL = 20000
const DEVICE_ID_KEY = 'echo.deviceId'
let socket: WebSocket | null = null
let reconnectTimer: ReturnType<typeof setTimeout> | undefined
let heartbeatTimer: ReturnType<typeof setInterval> | undefined
let stopped = true
let authenticated = false
let generation = 0
let receive: (frame: SocketFrame) => void = () => {}
let statusChanged: (ready: boolean) => void = () => {}

export function startChatSocket(onFrame: typeof receive, onStatus: typeof statusChanged) {
    receive = onFrame
    statusChanged = onStatus
    if (stopped === false) {
        return
    }
    stopped = false
    connect()
}

export function stopChatSocket() {
    stopped = true
    generation += 1
    authenticated = false
    clearTimeout(reconnectTimer)
    clearInterval(heartbeatTimer)
    socket?.close()
    socket = null
    statusChanged(false)
}

function connect() {
    const token = useAuthStore().accessToken
    if (stopped || token === null) {
        return
    }
    const currentGeneration = ++generation
    const protocol = location.protocol === 'https:' ? 'wss:' : 'ws:'
    const connection = new WebSocket(`${protocol}//${location.host}/ws`)
    socket = connection
    connection.onopen = () => {
        const deviceId = localStorage.getItem(DEVICE_ID_KEY) ?? crypto.randomUUID()
        localStorage.setItem(DEVICE_ID_KEY, deviceId)
        connection.send(JSON.stringify(frame('AUTH', {
            token, deviceId, platform: 'WEB', clientVersion: '0.1.0', protocolVersion: 1,
        })))
    }
    connection.onmessage = (event) => {
        if (generation !== currentGeneration) {
            return
        }
        handleIncoming(event.data)
    }
    connection.onclose = () => {
        if (generation !== currentGeneration) {
            return
        }
        authenticated = false
        clearInterval(heartbeatTimer)
        statusChanged(false)
        if (stopped === false) {
            reconnectTimer = setTimeout(connect, RECONNECT_DELAY)
        }
    }
    connection.onerror = () => connection.close()
}

function handleIncoming(payload: unknown) {
    try {
        const incoming: unknown = JSON.parse(String(payload))
        if (isRecord(incoming) === false || incoming.ver !== 1 || typeof incoming.type !== 'string'
            || isRecord(incoming.data) === false) {
            return
        }
        if (incoming.type === 'AUTH_OK') {
            authenticated = true
            statusChanged(true)
            clearInterval(heartbeatTimer)
            heartbeatTimer = setInterval(() => sendChatFrame('PING', { timestamp: Date.now() }), HEARTBEAT_INTERVAL)
        }
        if (incoming.type === 'KICK') {
            stopChatSocket()
            useAuthStore().clearAuthenticatedUser()
            return
        }
        if (incoming.type === 'ERROR' && authenticated === false) {
            void refreshConnection()
            return
        }
        receive(incoming as unknown as SocketFrame)
    } catch {
        // 无效网关帧不进入消息状态，避免污染已加载的记录。
    }
}

async function refreshConnection() {
    stopChatSocket()
    const restored = await useAuthStore().refreshSession()
    if (restored) {
        stopped = false
        connect()
    }
}

function frame(type: string, data: unknown, reqId: string = crypto.randomUUID()): SocketFrame {
    return { ver: 1, type, reqId, ts: Date.now(), data }
}

export function sendChatFrame(type: string, data: unknown, reqId?: string): boolean {
    if (authenticated === false || socket?.readyState !== WebSocket.OPEN) {
        return false
    }
    socket.send(JSON.stringify(frame(type, data, reqId)))
    return true
}
