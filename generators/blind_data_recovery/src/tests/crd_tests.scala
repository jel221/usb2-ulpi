import chisel3._
import chiseltest._
import org.scalatest.flatspec.AnyFlatSpec
import blind_data_recovery._

class CRDTest extends AnyFlatSpec with ChiselScalatestTester {
  behavior of "CRD"

  it should "initialize properly on reset" in {
    test(new CRD).withAnnotations(Seq(WriteVcdAnnotation)) { c =>
      c.io.reset.poke(true.B)
      c.clock.step(1)
      c.io.reset.poke(false.B)

      // Should all be 0 after reset
      c.io.CRD.expect(false.B)
      c.io.ADD.expect(false.B)
      c.io.DROP.expect(false.B)
    }
  }

  it should "detect transitions and assert ADD/DROP correctly" in {
    test(new CRD).withAnnotations(Seq(WriteVcdAnnotation)) { c =>
      def applyData(value: Int): Unit = {
        (0 until 5).foreach { i =>
          c.io.data(i).poke(((value >> (4 - i)) & 1).B)
        }
        c.clock.step(1)
      }

      // Reset first
      c.io.reset.poke(true.B)
      c.clock.step(1)
      c.io.reset.poke(false.B)

      applyData(0x00)
      c.clock.step(1)

      // Case 3
      applyData(0x1F)  // 11111
      c.clock.step(1)

      c.io.CRD.expect(true.B)
      c.io.ADD.expect(false.B)
      c.io.DROP.expect(false.B)

      // Case 4
      applyData(0x18)  // 11000
      c.clock.step(1)

      c.io.CRD.expect(false.B)
      c.io.ADD.expect(false.B)
      c.io.DROP.expect(false.B)

      // Case 5
      applyData(0x03)  // 00011
      c.clock.step(1)

      c.io.CRD.expect(false.B)
      c.io.ADD.expect(false.B)
      c.io.DROP.expect(true.B)

      // Case 2
      applyData(0x1E)  // 11110
      c.clock.step(1)
      c.io.CRD.expect(true.B)
      c.io.ADD.expect(false.B)
      c.io.DROP.expect(false.B)  
      // Case 0
      applyData(0x0F)  // 01111
      c.clock.step(1)
      c.io.CRD.expect(true.B)
      c.io.ADD.expect(false.B)
      c.io.DROP.expect(false.B)

      // Case 3 (again)
      applyData(0x1F)  // 11111
      c.clock.step(1)
      c.io.CRD.expect(true.B)
      c.io.ADD.expect(false.B)
      c.io.DROP.expect(false.B)

    }
  }
}
