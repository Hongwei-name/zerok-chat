export const MAX_MESSAGE_TEXT_LENGTH = 4000

export function normalizeMessageText(value: string): string | null {
    const text = value.trim()
    if (text.length === 0 || text.length > MAX_MESSAGE_TEXT_LENGTH) {
        return null
    }
    return text
}
