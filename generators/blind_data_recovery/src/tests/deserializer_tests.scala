import chisel3._
import chiseltest._
import org.scalatest.flatspec.AnyFlatSpec
import blind_data_recovery._

class DeserializerTest extends AnyFlatSpec with ChiselScalatestTester {
  behavior of "Deserializer (LSB-first)"

  it should "deserialize LSB-first byte correctly" in {
    test(new Deserializer) { c =>
      val testByte = "b10110011".U(8.W)       // Expected output
      val bits = testByte.asBools             // LSB-first input stream

      for ((bit, idx) <- bits.zipWithIndex) {
        c.io.serial_in.poke(bit)
        c.clock.step()

        if (idx == 7) {
          c.io.byte_valid.expect(true.B)
          c.io.byte_out.expect(testByte)
        } else {
          c.io.byte_valid.expect(false.B)
        }
      }
    }
  }
}
