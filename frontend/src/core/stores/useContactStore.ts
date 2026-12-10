import { defineStore } from 'pinia'
import { useAuthStore } from './useAuthStore'

export interface Contact {
  userId: string
  nickname: string
  avatarUrl: string | null
}

export type ContactErrorCode =
  | 'unauthorized'
  | 'forbidden'
  | 'unavailable'
  | 'invalidResponse'

type ContactStatus = 'idle' | 'loading' | 'ready' | 'error'

const CONTACTS_ENDPOINT = '/api/v1/contacts'

export const useContactStore = defineStore('contacts', {
  state: () => ({
    contacts: [] as Contact[],
    status: 'idle' as ContactStatus,
    errorCode: null as ContactErrorCode | null,
  }),
  actions: {
    clear() {
      this.contacts = []
      this.status = 'idle'
      this.errorCode = null
    },
    async loadContacts() {
      if (this.status === 'ready' || this.status === 'loading') {
        return
      }

      const authStore = useAuthStore()
      if (authStore.accessToken === null) {
        this.setError('unauthorized')
        return
      }

      this.status = 'loading'
      this.errorCode = null

      try {
        let response = await requestContacts(authStore.accessToken)
        if (response.status === 401) {
          const refreshed = await authStore.refreshSession()
          if (!refreshed || authStore.accessToken === null) {
            this.setError('unauthorized')
            return
          }

          response = await requestContacts(authStore.accessToken)
        }

        if (!response.ok) {
          if (response.status === 401) {
            authStore.clearAuthenticatedUser()
          }
          this.setError(getContactErrorCode(response.status))
          return
        }

        const payload: unknown = await response.json()
        const contacts = parseContacts(payload)
        if (contacts === null) {
          this.setError('invalidResponse')
          return
        }

        this.contacts = contacts
        this.status = 'ready'
      } catch {
        this.setError('unavailable')
      }
    },
    setError(errorCode: ContactErrorCode) {
      this.contacts = []
      this.status = 'error'
      this.errorCode = errorCode
    },
  },
})

async function requestContacts(accessToken: string) {
  return fetch(CONTACTS_ENDPOINT, {
    headers: {
      Authorization: `Bearer ${accessToken}`,
    },
  })
}

function getContactErrorCode(status: number): ContactErrorCode {
  if (status === 401) {
    return 'unauthorized'
  }
  if (status === 403) {
    return 'forbidden'
  }

  return 'unavailable'
}

function parseContacts(payload: unknown): Contact[] | null {
  if (!Array.isArray(payload)) {
    return null
  }

  const contacts: Contact[] = []
  for (const value of payload) {
    if (!isRecord(value)) {
      return null
    }

    const avatarUrl = value.avatarUrl
    if (
      typeof value.userId !== 'string'
      || typeof value.nickname !== 'string'
      || (avatarUrl !== null && avatarUrl !== undefined && typeof avatarUrl !== 'string')
    ) {
      return null
    }

    contacts.push({
      userId: value.userId,
      nickname: value.nickname,
      avatarUrl: typeof avatarUrl === 'string' ? avatarUrl : null,
    })
  }

  return contacts
}

function isRecord(value: unknown): value is Record<string, unknown> {
  return typeof value === 'object' && value !== null && !Array.isArray(value)
}
