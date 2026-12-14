import { defineStore } from 'pinia'
import {
    acceptFriendRequest,
    listPendingFriendRequests,
    rejectFriendRequest,
    type FriendRequest,
} from '../api/friendshipApi'
import { authenticatedRequest } from '../http/authenticatedRequest'
import { RequestException } from '../http/request'
import { useAuthStore } from './useAuthStore'
import { useContactStore } from './useContactStore'

type RequestStatus = 'idle' | 'loading' | 'ready' | 'error'
type RequestAction = 'accept' | 'reject'

export const useFriendRequestStore = defineStore('friendRequests', {
    state: () => ({
        requests: [] as FriendRequest[],
        status: 'idle' as RequestStatus,
        errorMessage: '',
        actionError: '',
        successMessage: '',
        processingUserId: null as string | null,
        ownerId: null as string | null,
        revision: 0,
    }),
    actions: {
        clear() {
            this.revision += 1
            this.requests = []
            this.status = 'idle'
            this.errorMessage = ''
            this.actionError = ''
            this.successMessage = ''
            this.processingUserId = null
            this.ownerId = useAuthStore().userId
        },
        async loadRequests() {
            const authStore = useAuthStore()
            if (this.ownerId !== authStore.userId) {
                this.clear()
            }
            if (this.status === 'loading' || this.processingUserId !== null || authStore.userId === null) {
                return
            }
            const revision = this.revision
            this.status = 'loading'
            this.errorMessage = ''
            try {
                const requests = await authenticatedRequest(authStore, listPendingFriendRequests)
                if (this.isCurrentSession(revision) === false) {
                    return
                }
                this.requests = requests
                this.status = 'ready'
            } catch (error) {
                if (this.isCurrentSession(revision) === false) {
                    return
                }
                this.requests = []
                this.status = 'error'
                this.errorMessage = getRequestError(error)
            }
        },
        isCurrentSession(revision: number): boolean {
            return this.revision === revision && this.ownerId === useAuthStore().userId
        },
        async resolveRequest(userId: string, action: RequestAction) {
            const exists = this.requests.some((request) => request.userId === userId)
            const blocked = this.status !== 'ready' || this.processingUserId !== null || exists === false
            if (blocked || this.ownerId !== useAuthStore().userId) {
                return
            }
            const revision = this.revision
            this.processingUserId = userId
            this.actionError = ''
            this.successMessage = ''
            try {
                const send = action === 'accept' ? acceptFriendRequest : rejectFriendRequest
                await authenticatedRequest(useAuthStore(), (token) => send(userId, token))
            } catch (error) {
                if (this.isCurrentSession(revision)) {
                    this.actionError = getRequestError(error)
                    this.processingUserId = null
                }
                return
            }
            if (this.isCurrentSession(revision) === false) {
                return
            }
            this.requests = this.requests.filter((request) => request.userId !== userId)
            this.successMessage = action === 'accept' ? '已接受好友申请' : '已拒绝好友申请'
            try {
                if (action === 'accept') {
                    await this.refreshContacts(revision)
                }
            } finally {
                if (this.isCurrentSession(revision)) {
                    this.processingUserId = null
                }
            }
        },
        async refreshContacts(revision: number) {
            const contactStore = useContactStore()
            try {
                contactStore.clear()
                await contactStore.loadContacts()
            } catch {
                if (this.isCurrentSession(revision)) {
                    this.actionError = '好友申请已接受，通讯录刷新失败，请在通讯录重试'
                }
                return
            }
            if (this.isCurrentSession(revision) && contactStore.status === 'error') {
                this.actionError = '好友申请已接受，通讯录刷新失败，请在通讯录重试'
            }
        },
    },
})

function getRequestError(error: unknown): string {
    if (error instanceof RequestException === false) {
        return '请求失败，请重试'
    }
    if (error.status === 401) {
        return '登录已过期，请重新登录'
    }
    if (error.status === 403) {
        return '当前操作未获授权'
    }
    if (error.kind === 'invalidResponse') {
        return '服务响应异常，请刷新后重试'
    }
    if (error.kind === 'business' || error.status === 400 || error.status === 409) {
        return '申请状态可能已变更，请刷新后重试'
    }
    return '请求失败或结果未确认，请刷新后重试'
}
