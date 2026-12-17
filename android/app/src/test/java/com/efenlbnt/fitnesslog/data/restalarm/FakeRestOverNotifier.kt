package com.efenlbnt.fitnesslog.data.restalarm

/** Records calls; [isShown] is whether the notification would be visible after them. */
class FakeRestOverNotifier : RestOverNotifier {

    val calls = mutableListOf<String>()
    var isShown = false
        private set

    override fun show() {
        calls += "show"
        isShown = true
    }

    override fun cancel() {
        calls += "cancel"
        isShown = false
    }
}
