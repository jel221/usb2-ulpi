package blind_data_recovery

import chisel3._
import chiseltest._
import org.scalatest.flatspec.AnyFlatSpec

class BlindDataRecoveryTestHarness extends Module {
  val io = IO(new Bundle {
    val data_in   = Input(Bool())
    val reset     = Input(Bool())
    val data_out  = Output(Bool())
    val out_valid = Output(Bool())
  })

  val uut = Module(new BlindDataRecovery())
  uut.io.serial_clk := clock
  uut.io.logic_clk := clock
  uut.io.data_in := io.data_in
  uut.io.reset := io.reset

  io.data_out := uut.io.data_out
  io.out_valid := uut.io.out_valid
}

class BlindDataRecoveryTest extends AnyFlatSpec with ChiselScalatestTester {
  behavior of "BlindDataRecoveryTest"

  it should "recover a clean bitstream from a controlled oversampled input" in {
    test(new BlindDataRecoveryTestHarness).withAnnotations(Seq(WriteVcdAnnotation)) { c =>
      def stepOversample(bit: Boolean): Unit = {
        c.io.data_in.poke(bit.B)
        c.clock.step(1)
      }

      // Reset system
      c.io.reset.poke(true.B)
      c.clock.step(2)
      c.io.reset.poke(false.B)

      // Simulate 3 bit transitions: 0 → 1 → 0, with clean edges oversampled
      // Each bit consists of 5 samples
      val stream = Seq(
        false, false, false, false, false, // bit 0
        true,  true,  true,  true,  true,  // bit 1
        false, false, false, false, false  // bit 0
      )

      println("\n=== Start Test: 0 → 1 → 0 ===")

      for ((bit, i) <- stream.zipWithIndex) {
        stepOversample(bit)

        // Every 5 samples = 1 data bit -> check the output
        if ((i + 1) % 5 == 0) {
          val outBit = c.io.data_out.peek().litToBoolean
          println(s"Sample $i: output = $outBit valid = ${c.io.out_valid.peek().litToBoolean}")
        }
      }

    }
  }
}
