package com.iris.assistant
import org.junit.Test
import org.junit.Assert.*
class SupervisorTest {
 @Test fun waitsAndDeduplicates() {
  val p=Supervisor(1)
  assertFalse(p.eligible(0,"a",true))
  assertFalse(p.eligible(14999,"a",true))
  assertTrue(p.eligible(15000,"a",true))
  p.record(15000,"a")
  assertTrue(p.exhausted())
  assertFalse(p.eligible(90000,"a",true))
 }
 @Test fun busyResetsStability() {
  val p=Supervisor()
  assertFalse(p.eligible(0,"a",true))
  assertFalse(p.eligible(16000,"a",false))
  assertFalse(p.eligible(17000,"a",true))
  assertTrue(p.eligible(32000,"a",true))
 }
 @Test fun cooldownAndChangedResponse() {
  val p=Supervisor(3)
  assertFalse(p.eligible(0,"first",true))
  assertTrue(p.eligible(15000,"first",true))
  p.record(15000,"first")
  assertFalse(p.eligible(16000,"second",true))
  assertFalse(p.eligible(74000,"second",true))
  assertTrue(p.eligible(75000,"second",true))
 }
 @Test fun blankContentNeverTriggers() {
  val p=Supervisor()
  assertFalse(p.eligible(0,"",true))
  assertFalse(p.eligible(90000,"",true))
 }
}
