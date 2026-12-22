import { FirebaseError } from 'firebase/app'

export function toAuthMessage(error: unknown): string {
  if (error instanceof FirebaseError) {
    switch (error.code) {
      case 'auth/network-request-failed':
        return 'Sem conexão. Verifique sua internet e tente novamente.'
      case 'auth/invalid-credential':
      case 'auth/invalid-email':
      case 'auth/user-not-found':
      case 'auth/wrong-password':
      case 'auth/user-disabled':
        return 'E-mail ou senha incorretos.'
      case 'auth/too-many-requests':
        return 'Muitas tentativas. Aguarde um pouco e tente de novo.'
    }
  }
  return 'Não foi possível concluir. Tente novamente.'
}
