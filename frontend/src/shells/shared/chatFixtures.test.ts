import { describe, expect, it } from 'vitest'
import { createChatPreviews, matchesConversationSearch } from './chatFixtures'

describe('chat preview search', () => {
  it('searches message text and file names', () => {
    const conversation = createChatPreviews()[0]

    expect(matchesConversationSearch(conversation, '错误提示')).toBe(true)
    expect(matchesConversationSearch(conversation, '首页交互清单.PDF')).toBe(true)
    expect(matchesConversationSearch(conversation, '不存在的内容')).toBe(false)
  })
})
