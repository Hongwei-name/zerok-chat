import 'fake-indexeddb/auto'
import { afterEach, describe, expect, it } from 'vitest'
import { DexieChatStorage } from './DexieChatStorage'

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
    await storage.putMessage({ msgId: 'm3', convId: 'c1', seq: 3, payload: 'third' })
    await storage.putMessage({ msgId: 'm2', convId: 'c1', seq: 2, payload: 'second' })
    await storage.putMessage({ msgId: 'other', convId: 'c2', seq: 4, payload: 'other' })

    await expect(storage.getMessages('c1', 1, 10)).resolves.toEqual([
      { msgId: 'm2', convId: 'c1', seq: 2, payload: 'second' },
      { msgId: 'm3', convId: 'c1', seq: 3, payload: 'third' },
    ])
  })
})
