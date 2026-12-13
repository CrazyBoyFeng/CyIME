package com.kingzcheung.xime.viewmodel

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

enum class ShiftMode {
    OFF, SINGLE, CAPS, HELD;

    val isShifted: Boolean get() = this != OFF

    /** 快速连按时键面可能尚未重组，提交字母以当前状态为准；动作名不参与转换。 */
    fun applyToKey(key: String): String =
        if (key.length == 1 && (key[0] in 'a'..'z' || key[0] in 'A'..'Z')) {
            if (isShifted) key.uppercase() else key.lowercase()
        } else key
}

/** 图标、键帽与输入共用一个状态，避免大小写开关和锁定状态脱节。 */
internal class KeyboardShiftState {
    private val _mode = MutableStateFlow(ShiftMode.OFF)
    val mode = _mode.asStateFlow()

    private var beforeHold = ShiftMode.OFF
    private var usedWhileHeld = false

    /** 句首自动大写预按下的 Single（#682）：true 表示当前的单次大写是输入服务替用户按下的。 */
    private var autoCaps = false
    private var beforeHoldAutoCaps = false

    fun beginHold() {
        if (_mode.value == ShiftMode.HELD) return
        beforeHold = _mode.value
        beforeHoldAutoCaps = autoCaps && _mode.value == ShiftMode.SINGLE
        usedWhileHeld = false
        _mode.value = ShiftMode.HELD
    }

    /** Returns whether another key used the held modifier; the button then suppresses its tap. */
    fun endHold(): Boolean {
        val used = usedWhileHeld
        if (_mode.value == ShiftMode.HELD) {
            _mode.value = if (used && beforeHold == ShiftMode.SINGLE) ShiftMode.OFF else beforeHold
            // 没打字就松手：回到的 Single 还是原来那个自动预按的；打了一个字：预按跟着用掉。
            autoCaps = _mode.value == ShiftMode.SINGLE && beforeHoldAutoCaps
        }
        usedWhileHeld = false
        return used
    }

    fun singleTap() {
        autoCaps = false
        _mode.value = if (_mode.value == ShiftMode.OFF) ShiftMode.SINGLE else ShiftMode.OFF
    }

    fun doubleTap() {
        autoCaps = false
        _mode.value = if (_mode.value == ShiftMode.CAPS) ShiftMode.OFF else ShiftMode.CAPS
    }

    fun setShifted(shifted: Boolean) {
        if (!shifted) reset()
        else if (_mode.value == ShiftMode.OFF) _mode.value = ShiftMode.SINGLE
    }

    /**
     * 句首要自动大写（#682）：打字母前先把 Shift 预按成单次大写——Shift 键和键帽跟着显示大写，
     * 用户不再猜下一个字母会不会被换成大写；大小写照旧走同一条 Shift 通道，
     * 打一个字符单次大写照常复位。用户自己点 Shift、双击锁定或按住时，以用户的动作为准（autoCaps 清掉）。
     */
    fun setAutoCaps(on: Boolean) {
        if (on) {
            autoCaps = true
            if (_mode.value == ShiftMode.OFF) _mode.value = ShiftMode.SINGLE
        } else if (autoCaps) {
            autoCaps = false
            if (_mode.value == ShiftMode.SINGLE) _mode.value = ShiftMode.OFF
        }
    }

    fun onCharacterTyped() {
        if (_mode.value == ShiftMode.HELD) usedWhileHeld = true
        else if (_mode.value == ShiftMode.SINGLE) reset()
    }

    /**
     * 清掉单次大写和大写锁定。手指还按着 Shift 时保持按住（引擎部署完、换输入框、切中英都会重置键盘，
     * 不能替用户松开 Shift，用户 10-25：CyLM 的 M 变小写），松手后回到小写。
     */
    fun reset() {
        beforeHold = ShiftMode.OFF
        beforeHoldAutoCaps = false
        if (_mode.value == ShiftMode.HELD) return
        usedWhileHeld = false
        autoCaps = false
        _mode.value = ShiftMode.OFF
    }
}
