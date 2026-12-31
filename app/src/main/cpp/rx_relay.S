    .text
    .balign 4
    .global rx_relay
    .hidden rx_relay
    .type rx_relay, %function

// Entered from libapp.so + 0x65a84c. The first 16 bytes of the Dart
// RxObjectMixin::value= setter were replaced by:
//   ldr x16, #8 ; br x16 ; .quad rx_relay
// The original first four instructions are replayed before jumping back.
rx_relay:
    stp     x29, x30, [sp, #-64]!
    stp     x1, x2, [sp, #16]
    stp     x3, x4, [sp, #32]
    str     x15, [sp, #48]

    mov     x0, sp
    bl      rx_before

    ldr     x15, [sp, #48]
    ldp     x3, x4, [sp, #32]
    ldp     x1, x2, [sp, #16]
    ldp     x29, x30, [sp], #64

    // Replay 0x65a84c..0x65a858 verbatim.
    stp     x29, x30, [x15, #-16]!
    mov     x29, x15
    sub     x15, x15, #32
    mov     x4, x1
    mov     x3, x2

    adrp    x16, g_rx_return
    ldr     x16, [x16, :lo12:g_rx_return]
    br      x16
    .size rx_relay, .-rx_relay

    .data
    .balign 8
    .global g_rx_return
    .hidden g_rx_return
    .type g_rx_return, %object
g_rx_return:
    .xword 0
    .size g_rx_return, 8

    .section .note.GNU-stack, "", %progbits
