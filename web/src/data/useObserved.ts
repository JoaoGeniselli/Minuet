import { useEffect, useState } from 'react'

export type Observed<T> =
  | { status: 'loading' }
  | { status: 'success'; data: T }
  | { status: 'error'; message: string }

export function useObserved<T>(
  uid: string,
  observe: (uid: string, onData: (data: T) => void, onError: (error: Error) => void) => () => void,
): Observed<T> {
  const [state, setState] = useState<Observed<T>>({ status: 'loading' })

  useEffect(() => {
    return observe(
      uid,
      (data) => setState({ status: 'success', data }),
      (error) => setState({ status: 'error', message: error.message }),
    )
  }, [uid, observe])

  return state
}
