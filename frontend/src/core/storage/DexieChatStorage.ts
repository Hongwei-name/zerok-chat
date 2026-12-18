import Dexie, { type Table } from 'dexie'
import type { ChatStorage, DraftRecord, OutboxItem, StoredMessage } from './ChatStorage'

export class DexieChatStorage extends Dexie implements ChatStorage {
    private readonly messageTable: Table<StoredMessage, string>
    private readonly outboxTable: Table<OutboxItem, string>
    private readonly draftTable: Table<DraftRecord, string>

    constructor(accountId: string) {
        super(`echo-chat:${accountId}`)
        this.version(1).stores({
            messages: 'msgId, convId, [convId+seq]',
        })
        this.version(2).stores({
            messages: 'msgId, convId, [convId+seq]',
            outbox: 'clientMsgId, convId, createdAt',
            drafts: 'convId',
        })
        this.messageTable = this.table('messages')
        this.outboxTable = this.table('outbox')
        this.draftTable = this.table('drafts')
    }

    async putMessage(message: StoredMessage): Promise<void> {
        await this.messageTable.put(message)
    }

    async getMessages(convId: string, afterSeq: number, limit: number): Promise<StoredMessage[]> {
        return this.messageTable
            .where('[convId+seq]')
            .between([convId, afterSeq], [convId, Dexie.maxKey], true, true)
            .limit(limit)
            .toArray()
    }

    async listMessages(): Promise<StoredMessage[]> {
        return this.messageTable.toArray()
    }

    async listOutbox(): Promise<OutboxItem[]> {
        return this.outboxTable.orderBy('createdAt').toArray()
    }

    async putOutbox(item: OutboxItem): Promise<void> {
        await this.outboxTable.put(item)
    }

    async removeOutbox(clientMsgId: string): Promise<void> {
        await this.outboxTable.delete(clientMsgId)
    }

    async listDrafts(): Promise<DraftRecord[]> {
        return this.draftTable.toArray()
    }

    async putDraft(draft: DraftRecord): Promise<void> {
        await this.draftTable.put(draft)
    }

    async removeDraft(convId: string): Promise<void> {
        await this.draftTable.delete(convId)
    }

    close(): void {
        super.close()
    }
}
