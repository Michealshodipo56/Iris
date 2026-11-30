package com.iris.assistant

/** Narrow device boundary; production implementations continue to validate Android screen state. */
interface DeviceControls {
    fun observe(): ScreenController.Snapshot?
    fun click(snapshot: ScreenController.Snapshot,index: Int): Boolean
    fun longPress(snapshot: ScreenController.Snapshot,index: Int): Boolean
    fun submitEditor(snapshot: ScreenController.Snapshot,index: Int): Boolean
    fun selectAll(snapshot: ScreenController.Snapshot,index: Int): Boolean
    fun type(snapshot: ScreenController.Snapshot,index: Int,text: String): Boolean
    fun scroll(snapshot: ScreenController.Snapshot,index: Int,forward: Boolean): Boolean
    fun clipboard(snapshot: ScreenController.Snapshot,index: Int,operation: String): Boolean
    fun swipe(snapshot: ScreenController.Snapshot,direction: String): Boolean
    fun back(): Boolean
    fun home(): Boolean
}

fun interface ApplicationControls {
    fun open(name: String): Boolean
}
