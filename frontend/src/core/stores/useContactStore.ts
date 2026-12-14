import { defineStore } from 'pinia'
import { listContacts, type Contact } from '../api/contactApi'
import { authenticatedRequest } from '../http/authenticatedRequest'
import { RequestException } from '../http/request'
import { useAuthStore } from './useAuthStore'

export type { Contact } from '../api/contactApi'

export type ContactErrorCode = 'unauthorized' | 'forbidden' | 'unavailable' | 'invalidResponse'
type ContactStatus = 'idle' | 'loading' | 'ready' | 'error'

export const useContactStore = defineStore('contacts', {
    state: () => ({
        contacts: [] as Contact[],
        status: 'idle' as ContactStatus,
        errorCode: null as ContactErrorCode | null,
        ownerId: null as string | null,
        revision: 0,
    }),
    actions: {
        clear() {
            this.revision += 1
            this.ownerId = useAuthStore().userId
            this.contacts = []
            this.status = 'idle'
            this.errorCode = null
        },
        async loadContacts(force = false) {
            const authStore = useAuthStore()
            if (this.ownerId !== authStore.userId) {
                this.clear()
            }
            const cached = this.status === 'ready' && force === false
            if (cached || this.status === 'loading' || authStore.userId === null) {
                return
            }
            const revision = this.revision
            this.status = 'loading'
            this.errorCode = null
            try {
                const contacts = await authenticatedRequest(authStore, listContacts)
                if (this.revision !== revision || this.ownerId !== authStore.userId) {
                    return
                }
                this.contacts = contacts
                this.status = 'ready'
            } catch (error) {
                if (this.revision !== revision || this.ownerId !== authStore.userId) {
                    return
                }
                this.setError(getContactErrorCode(error))
            }
        },
        setError(errorCode: ContactErrorCode) {
            this.contacts = []
            this.status = 'error'
            this.errorCode = errorCode
        },
    },
})

function getContactErrorCode(error: unknown): ContactErrorCode {
    if (error instanceof RequestException === false) {
        return 'unavailable'
    }
    if (error.status === 401) {
        return 'unauthorized'
    }
    if (error.status === 403) {
        return 'forbidden'
    }
    if (error.kind === 'invalidResponse') {
        return 'invalidResponse'
    }
    return 'unavailable'
}
