export interface StoredMessage {
  msgId: string
  convId: string
  seq: number
  payload: unknown
}

export interface ChatStorage {
  putMessage(message: StoredMessage): Promise<void>
  getMessages(convId: string, afterSeq: number, limit: number): Promise<StoredMessage[]>
  close(): void
}
