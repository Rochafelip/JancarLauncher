package com.rocha.jancarlauncher.obd

/** Últimas [capacity] leituras de um sensor (para o mini-gráfico) e o mínimo/máximo da sessão inteira. */
class SampleRing(private val capacity: Int = 120) {
    private val buf = ArrayDeque<Float>()
    var min: Float? = null
        private set
    var max: Float? = null
        private set

    @Synchronized
    fun add(v: Float) {
        if (buf.size == capacity) buf.removeFirst()
        buf.addLast(v)
        min = min?.let { minOf(it, v) } ?: v
        max = max?.let { maxOf(it, v) } ?: v
    }

    @Synchronized
    fun values(): List<Float> = buf.toList()
}
