package blind_data_recovery

import chisel3._
import chiseltest._
import org.scalatest.flatspec.AnyFlatSpec

class BlindDataRecoveryTestHarness2 extends Module {
  val io = IO(new Bundle {
    val data_in   = Input(Vec(5, Bool()))
    val reset     = Input(Bool())
    val data_out  = Output(Bool())
    val out_valid = Output(Bool())
  })

  val uut = Module(new BlindDataRecoveryNoOversampler())
  uut.io.logic_clk := clock
  uut.io.data_in := io.data_in
  uut.io.reset := io.reset

  io.data_out := uut.io.data_out
  io.out_valid := uut.io.out_valid
}

class BDRnoOversamplerTest extends AnyFlatSpec with ChiselScalatestTester {
  behavior of "BlindDataRecoveryTest"

  it should "recover a clean bitstream from a controlled oversampled input" in {
    test(new BlindDataRecoveryTestHarness2).withAnnotations(Seq(WriteVcdAnnotation)) { c =>
      def applyData(bits: Seq[Boolean]): Unit = {
        require(bits.length == 5, s"Expected 5 bits, got ${bits.length}")
        bits.zipWithIndex.foreach { case (bit, i) =>
          c.io.data_in(i).poke(bit.B)
        }
        c.clock.step(1)
      }

      // Reset system
      c.io.reset.poke(true.B)
      c.clock.step(2)
      c.io.reset.poke(false.B)

      // Simulate 3 bit transitions: 0 → 1 → 0, each sampled 5 times
      val stream1 = Seq(false, false, false, false, false)
      val stream2 = Seq(true,  true,  true,  true,  true)  
      val stream3 = Seq(false, false, false, false, false)  

      println("\n=== Start Test: 0 → 1 → 0 ===")

      applyData(stream1)
      c.clock.step(13)
      println(s"Output: ${c.io.data_out.peek().litToBoolean}, Valid: ${c.io.out_valid.peek().litToBoolean}")


      applyData(stream2)
      c.clock.step(13)
      println(s"Output: ${c.io.data_out.peek().litToBoolean}, Valid: ${c.io.out_valid.peek().litToBoolean}")

      applyData(stream3)
      c.clock.step(13)
      println(s"Output: ${c.io.data_out.peek().litToBoolean}, Valid: ${c.io.out_valid.peek().litToBoolean}")
    }
  }
}
