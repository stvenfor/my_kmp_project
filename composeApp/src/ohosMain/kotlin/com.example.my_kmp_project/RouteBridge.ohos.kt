package com.example.my_kmp_project

import com.example.my_kmp_project.core.router.shellRouteHost
import com.example.my_kmp_project.core.router.shellRouteIsToastOnly
import com.example.my_kmp_project.core.router.shellRoutePaneKey
import com.example.my_kmp_project.core.router.shellRoutePath
import com.example.my_kmp_project.core.router.shellRouteTab
import com.example.my_kmp_project.core.router.shellRouteToast
import kotlinx.cinterop.ByteVar
import kotlinx.cinterop.CPointer
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.set
import kotlinx.cinterop.toKString
import kotlin.experimental.ExperimentalNativeApi

/**
 * Harmony (ArkTS) route bridge — thin `@CName` wrappers over the shared
 * [ShellRouteBridge] accessors, so ArkTS keeps no label/path mirror of its own.
 *
 * Contract (mirrors the auth bridge): input as UTF-8 pointer, output copied into
 * `buf` with NUL terminator; returns written byte count, or -1 when buf/cap invalid.
 * Symbol names are ABI — keep them in sync with `napi_init.cpp` and `Index.d.ts`.
 */
@OptIn(ExperimentalNativeApi::class, ExperimentalForeignApi::class)
private fun copyRouteValue(
    value: String,
    buf: CPointer<ByteVar>?,
    cap: Int,
): Int {
    if (buf == null || cap <= 0) return -1
    val bytes = value.encodeToByteArray()
    val n = minOf(bytes.size, cap - 1)
    var i = 0
    while (i < n) {
        buf[i] = bytes[i]
        i++
    }
    buf[n] = 0
    return n
}

@OptIn(ExperimentalNativeApi::class, ExperimentalForeignApi::class)
private fun rawArg(rawPtr: CPointer<ByteVar>?): String = rawPtr?.toKString().orEmpty()

@OptIn(ExperimentalNativeApi::class, ExperimentalForeignApi::class)
@CName("KnRoutePath")
fun KnRoutePath(
    rawPtr: CPointer<ByteVar>?,
    buf: CPointer<ByteVar>?,
    cap: Int,
): Int = copyRouteValue(shellRoutePath(rawArg(rawPtr)), buf, cap)

@OptIn(ExperimentalNativeApi::class, ExperimentalForeignApi::class)
@CName("KnRouteHost")
fun KnRouteHost(
    rawPtr: CPointer<ByteVar>?,
    buf: CPointer<ByteVar>?,
    cap: Int,
): Int = copyRouteValue(shellRouteHost(rawArg(rawPtr)), buf, cap)

@OptIn(ExperimentalNativeApi::class, ExperimentalForeignApi::class)
@CName("KnRouteTab")
fun KnRouteTab(
    rawPtr: CPointer<ByteVar>?,
    buf: CPointer<ByteVar>?,
    cap: Int,
): Int = copyRouteValue(shellRouteTab(rawArg(rawPtr)), buf, cap)

@OptIn(ExperimentalNativeApi::class, ExperimentalForeignApi::class)
@CName("KnRouteToast")
fun KnRouteToast(
    rawPtr: CPointer<ByteVar>?,
    buf: CPointer<ByteVar>?,
    cap: Int,
): Int = copyRouteValue(shellRouteToast(rawArg(rawPtr)), buf, cap)

@OptIn(ExperimentalNativeApi::class, ExperimentalForeignApi::class)
@CName("KnRoutePaneKey")
fun KnRoutePaneKey(
    rawPtr: CPointer<ByteVar>?,
    buf: CPointer<ByteVar>?,
    cap: Int,
): Int = copyRouteValue(shellRoutePaneKey(rawArg(rawPtr)), buf, cap)

/** 1 when Flutter shows a toast instead of opening a page, else 0. */
@OptIn(ExperimentalNativeApi::class, ExperimentalForeignApi::class)
@CName("KnRouteIsToastOnly")
fun KnRouteIsToastOnly(rawPtr: CPointer<ByteVar>?): Int =
    if (shellRouteIsToastOnly(rawArg(rawPtr))) 1 else 0
