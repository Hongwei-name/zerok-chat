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
            this.status = 'loading'
            this.errorCode = null
            try {
                this.contacts = await authenticatedRequest(useAuthStore(), listContacts)
                this.status = 'ready'
            } catch (error) {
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
