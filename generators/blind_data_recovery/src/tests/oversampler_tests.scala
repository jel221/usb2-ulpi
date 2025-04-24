import chisel3._
import chiseltest._
import org.scalatest.flatspec.AnyFlatSpec
import blind_data_recovery._

class OversamplerTest extends AnyFlatSpec with ChiselScalatestTester {
  "Oversampler" should "capture 5 copies of each input bit per logic clock" in {
    test(new Oversampler).withAnnotations(Seq(WriteVcdAnnotation)) { c =>
      val inputBits = Seq(1, 0, 1, 1)
      val serialPerLogic = 5

      for (bit <- inputBits) {
        // Step 1: On logic clock edge, set new data_in bit
        c.io.data_in.poke(bit.B)

        // Step 2: Wait for 5 serial clock cycles
        for (_ <- 0 until serialPerLogic) {
          c.clock.step(1) // advancing serial_clk
        }

        // Step 3: Verify that the shift register now contains 5 copies of the new bit
        for (i <- 0 until 5) {
          c.io.samples(i).expect(bit.B)
        }
      }
    }
  }
}
