package com.jondude1.rimplayer

import com.jondude1.rimplayer.net.Http
import com.jondude1.rimplayer.net.HttpResult
import java.io.IOException

/** Stands in for the game: answers by path, and records every call. */
class FakeHttp(private val down: Boolean = false, private val answer: (method: String, url: String, body: String?) -> HttpResult) : Http {
    val calls = mutableListOf<Triple<String, String, String?>>()

    override fun get(url: String, headers: Map<String, String>, timeoutMs: Int): HttpResult {
        if (down) throw IOException("connection refused")
        calls += Triple("GET", url, null)
        return answer("GET", url, null)
    }

    override fun post(url: String, body: String?, headers: Map<String, String>, timeoutMs: Int): HttpResult {
        if (down) throw IOException("connection refused")
        calls += Triple("POST", url, body)
        return answer("POST", url, body)
    }

    fun posts() = calls.filter { it.first == "POST" }
}

fun ok(data: String = "null") = HttpResult(200, """{"success":true,"data":$data,"errors":[]}""")
fun fail(msg: String) = HttpResult(200, """{"success":false,"data":null,"errors":["$msg"]}""")
