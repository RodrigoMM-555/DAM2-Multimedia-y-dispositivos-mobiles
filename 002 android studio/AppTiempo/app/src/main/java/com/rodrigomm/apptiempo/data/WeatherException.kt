package com.rodrigomm.apptiempo.data

sealed class WeatherException(message: String, cause: Throwable? = null) :
    Exception(message, cause) {

    class NoConnection(cause: Throwable) :
        WeatherException("No connection", cause)

    class Timeout(cause: Throwable) :
        WeatherException("Timeout", cause)

    class Server(val code: Int) :
        WeatherException("Server error: HTTP $code")

    class MalformedResponse(cause: Throwable) :
        WeatherException("Malformed response", cause)
}