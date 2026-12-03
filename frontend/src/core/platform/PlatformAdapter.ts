export type NotificationResult = 'ok' | 'denied' | 'unsupported'
export type VibrationStyle = 'light' | 'medium' | 'heavy'

export interface PlatformAdapter {
  notify(
    title: string,
    body: string,
    payload?: Record<string, unknown>,
  ): Promise<NotificationResult>
  copyToClipboard(text: string): Promise<void>
  pickFiles(accept: string, multiple: boolean): Promise<File[]>
  vibrate(style: VibrationStyle): Promise<void>
  getSafeAreaInsets(): { top: number; bottom: number; left: number; right: number }
  onKeyboardChange(callback: (height: number) => void): () => void
  onNetworkChange(callback: (online: boolean) => void): () => void
}
