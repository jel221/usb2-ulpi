import chisel3._
import chiseltest._
import org.scalatest.flatspec.AnyFlatSpec
import blind_data_recovery._

class OversamplerTest extends AnyFlatSpec with ChiselScalatestTester {
  "Oversampler" should "capture 5 copies of each input bit per logic clock" in {
    test(new OversamplerTestbench).withAnnotations(Seq(WriteVcdAnnotation)) { c =>
      val inputBits = Seq(1, 0, 1, 0, 1)
      val serialPerLogic = 5

      for (bit <- inputBits) {
        c.io.data_in.poke(bit.B)
        
        for (i <- 0 until serialPerLogic) {
          c.io.serial_clk_en.poke(true.B)
          c.clock.step(1)
          c.io.serial_clk_en.poke(false.B)
        }
        
        // Check one sample at a time to see which ones are failing
        for (i <- 0 until serialPerLogic) {
          c.io.samples(i).expect(bit.B)
        }
      }
    }
  }
}