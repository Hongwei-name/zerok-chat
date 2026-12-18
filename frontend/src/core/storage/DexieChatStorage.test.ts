import 'fake-indexeddb/auto'
import Dexie from 'dexie'
import { afterEach, describe, expect, it } from 'vitest'
import type { ChatMessage } from '../protocol/types'
import { DexieChatStorage } from './DexieChatStorage'

function sentMessage(msgId: string, convId: string, seq: number, text: string): ChatMessage {
    return {
        msgId,
        convId,
        seq,
        clientMsgId: `client-${msgId}`,
        senderId: '42',
        contentType: 'TEXT',
        content: { text },
        serverTime: 1000 + seq,
        deliveryState: 'SENT',
    }
}

describe('DexieChatStorage', () => {
    let storage: DexieChatStorage | undefined

    afterEach(async () => {
        if (storage) {
            await storage.delete()
            storage = undefined
        }
    })

    it('queries messages for one conversation after a sequence cursor', async () => {
        storage = new DexieChatStorage('storage-test')
        const third = sentMessage('m3', 'c1', 3, 'third')
        const second = sentMessage('m2', 'c1', 2, 'second')
        await storage.putMessage({ msgId: 'm3', convId: 'c1', seq: 3, payload: third })
        await storage.putMessage({ msgId: 'm2', convId: 'c1', seq: 2, payload: second })
        await storage.putMessage({ msgId: 'other', convId: 'c2', seq: 4, payload: sentMessage('other', 'c2', 4, 'other') })

        await expect(storage.getMessages('c1', 1, 10)).resolves.toEqual([
            { msgId: 'm2', convId: 'c1', seq: 2, payload: second },
            { msgId: 'm3', convId: 'c1', seq: 3, payload: third },
        ])
        await expect(storage.listMessages()).resolves.toHaveLength(3)
    })

    it('restores pending messages and drafts for the same account', async () => {
        storage = new DexieChatStorage('account-a')
        await storage.putOutbox({
            clientMsgId: 'pending-1', convId: 'c1', text: '待发送', createdAt: 100, state: 'SENDING',
        })
        await storage.putDraft({ convId: 'c1', text: '未提交草稿', updatedAt: 120 })

        const reopened = new DexieChatStorage('account-a')
        await expect(reopened.listOutbox()).resolves.toEqual([{
            clientMsgId: 'pending-1', convId: 'c1', text: '待发送', createdAt: 100, state: 'SENDING',
        }])
        await expect(reopened.listDrafts()).resolves.toEqual([
            { convId: 'c1', text: '未提交草稿', updatedAt: 120 },
        ])
        await reopened.removeOutbox('pending-1')
        await reopened.removeDraft('c1')
        await expect(reopened.listOutbox()).resolves.toEqual([])
        await expect(reopened.listDrafts()).resolves.toEqual([])
        reopened.close()
    })

    it('keeps version-one message cache when upgrading to outbox storage', async () => {
        const legacy = new Dexie('echo-chat:upgrade-test')
        legacy.version(1).stores({ messages: 'msgId, convId, [convId+seq]' })
        const message = sentMessage('legacy', 'c1', 1, 'cached')
        await legacy.table('messages').put({ msgId: 'legacy', convId: 'c1', seq: 1, payload: message })
        legacy.close()

        storage = new DexieChatStorage('upgrade-test')
        await expect(storage.listMessages()).resolves.toEqual([
            { msgId: 'legacy', convId: 'c1', seq: 1, payload: message },
        ])
        await expect(storage.listOutbox()).resolves.toEqual([])
        await expect(storage.listDrafts()).resolves.toEqual([])
    })
})
