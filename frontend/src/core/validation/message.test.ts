import { describe, expect, it } from 'vitest'
import { MAX_MESSAGE_TEXT_LENGTH, normalizeMessageText } from './message'

describe('message validation', () => {
    it('trims non-empty text and accepts the server length boundary', () => {
        expect(normalizeMessageText('  你好  ')).toBe('你好')
        const boundary = normalizeMessageText('a'.repeat(MAX_MESSAGE_TEXT_LENGTH))
        expect(boundary).toHaveLength(MAX_MESSAGE_TEXT_LENGTH)
    })

    it.each(['', '   \n\t ', 'a'.repeat(MAX_MESSAGE_TEXT_LENGTH + 1)])(
        'rejects blank or oversized text', (value) => {
            expect(normalizeMessageText(value)).toBeNull()
        },
    )
})
