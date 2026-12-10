export type LogActor =
  | { type: 'anonymous' }
  | { type: 'system' }
  | { type: 'user'; id: string }

export type LogOutcome = 'started' | 'succeeded' | 'failed'

interface FrontendLogEvent {
  actor: LogActor
  action: string
  outcome: LogOutcome
  details?: Record<string, string | number | boolean>
}

export function logFrontendEvent(event: FrontendLogEvent) {
  const entry = {
    timestamp: new Date().toISOString(),
    ...event,
  }

  if (event.outcome === 'failed') {
    console.error('[Echo]', entry)
    return
  }

  console.info('[Echo]', entry)
}
