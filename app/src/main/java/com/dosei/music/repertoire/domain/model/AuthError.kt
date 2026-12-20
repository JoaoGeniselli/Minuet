package com.dosei.music.repertoire.domain.model

sealed class AuthError : Exception() {
    class InvalidCredentials : AuthError()
    class Network : AuthError()
    class Unknown : AuthError()
}
