import Dexie, { type Table } from 'dexie'
import type { ChatStorage, StoredMessage } from './ChatStorage'

export class DexieChatStorage extends Dexie implements ChatStorage {
  private readonly messages: Table<StoredMessage, string>

  constructor(accountId: string) {
    super(`echo-chat:${accountId}`)
    this.version(1).stores({
      messages: 'msgId, convId, [convId+seq]',
    })
    this.messages = this.table('messages')
  }

  async putMessage(message: StoredMessage): Promise<void> {
    await this.messages.put(message)
  }

  async getMessages(convId: string, afterSeq: number, limit: number): Promise<StoredMessage[]> {
    return this.messages
      .where('[convId+seq]')
      .between([convId, afterSeq], [convId, Dexie.maxKey], true, true)
      .limit(limit)
      .toArray()
  }

  close(): void {
    super.close()
  }
}
