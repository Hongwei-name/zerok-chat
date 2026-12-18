import type { ChatStorage } from './ChatStorage'
import { DexieChatStorage } from './DexieChatStorage'

let activeAccountId: string | null = null
let activeStorage: ChatStorage | null = null

export function openChatStorage(accountId: string): ChatStorage {
    if (activeAccountId === accountId && activeStorage !== null) {
        return activeStorage
    }
    closeChatStorage()
    activeAccountId = accountId
    activeStorage = new DexieChatStorage(accountId)
    return activeStorage
}

export function getChatStorage(accountId: string | null): ChatStorage | null {
    if (accountId === null || activeAccountId !== accountId) {
        return null
    }
    return activeStorage
}

export function closeChatStorage(): void {
    const storage = activeStorage
    activeStorage = null
    activeAccountId = null
    storage?.close()
}
