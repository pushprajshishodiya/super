package com.superdevice.core.common.result

/**
 * Lightweight result wrapper used across every feature's domain/data layer
 * instead of throwing exceptions across module boundaries. Kept in
 * core:common so every module speaks the same success/error vocabulary.
 */
sealed interface SuperResult<out T> {
    data class Success<T>(val data: T) : SuperResult<T>
    data class Error(val throwable: Throwable, val message: String? = throwable.message) : SuperResult<Nothing>
    data object Loading : SuperResult<Nothing>
}

inline fun <T> SuperResult<T>.onSuccess(action: (T) -> Unit): SuperResult<T> {
    if (this is SuperResult.Success) action(data)
    return this
}

inline fun <T> SuperResult<T>.onError(action: (Throwable, String?) -> Unit): SuperResult<T> {
    if (this is SuperResult.Error) action(throwable, message)
    return this
}
