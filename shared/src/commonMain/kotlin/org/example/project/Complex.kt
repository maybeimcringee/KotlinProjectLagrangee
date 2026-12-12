package org.example.project

import kotlin.math.sqrt

class Complex(var re:Double, var im:Double) {
    operator fun plus(other: Complex): Complex {
        return Complex(re+other.re, im+other.im)
    }
    operator fun times(other: Complex): Complex {
        return Complex(re*other.re - im*other.im,
            im = re*other.im + im*other.re)
    }
    fun pow(n: Int): Complex {
        var result = Complex(1.0, 0.0)
        for (i in 1 until n) {
            result *= this
        }
        return result
    }
    fun abs() = sqrt(re * re + im * im)
}