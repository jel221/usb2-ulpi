package blind_data_recovery

import chisel3._
import chiseltest._
import org.scalatest.flatspec.AnyFlatSpec
import scala.collection.mutable.ArrayBuffer

class AddDropFIFOTests extends AnyFlatSpec with ChiselScalatestTester {

  behavior of "AddDropFIFO"

  it should "match a reference model for normal enqueue" in {
    test(new AddDropFIFO(8)) { c =>
      val fifoModel = ArrayBuffer.fill(8)(false)
      var token = 4

      val testData = Seq(true, false, true, true, false)

      for (bit <- testData) {
        // Simulate hardware behavior
        for (i <- (fifoModel.length - 1) to 1 by -1)
          fifoModel(i) = fifoModel(i - 1)
        fifoModel(0) = bit

        // Drive inputs
        c.io.data_in.poke(bit.B)
        c.io.insert.poke(false.B)
        c.io.drop.poke(false.B)
        c.clock.step()

        // Check model and DUT match
        c.io.data_out.expect(fifoModel(token).B)
      }
    }
  }

  it should "match a reference model for insert" in {
    test(new AddDropFIFO(8)) { c =>
      val fifoModel = ArrayBuffer.fill(8)(false)
      var token = 4

      val initialData = Seq(true, false, true)
      for (bit <- initialData) {
        for (i <- (fifoModel.length - 1) to 1 by -1)
          fifoModel(i) = fifoModel(i - 1)
        fifoModel(0) = bit

        c.io.data_in.poke(bit.B)
        c.io.insert.poke(false.B)
        c.io.drop.poke(false.B)
        c.clock.step()
      }

      // Now insert (we simulate insertion of ~nextBit)
      val nextBit = if (token + 1 < fifoModel.length) fifoModel(token + 1) else true
      for (i <- (fifoModel.length - 1) to 1 by -1)
        fifoModel(i) = fifoModel(i - 1)
      fifoModel(0) = !nextBit

      token = math.min(token + 1, fifoModel.length - 1)

      c.io.data_in.poke(false.B)
      c.io.insert.poke(true.B)
      c.io.drop.poke(false.B)
      c.clock.step()

      c.io.insert.poke(false.B)
      c.clock.step()

      c.io.data_out.expect(fifoModel(token).B)
    }
  }

  it should "match a reference model for drop" in {
    test(new AddDropFIFO(8)) { c =>
      val fifoModel = ArrayBuffer.fill(8)(false)
      var token = 4

      val testData = Seq(true, false, true, true)
      for (bit <- testData) {
        for (i <- (fifoModel.length - 1) to 1 by -1)
          fifoModel(i) = fifoModel(i - 1)
        fifoModel(0) = bit

        c.io.data_in.poke(bit.B)
        c.io.insert.poke(false.B)
        c.io.drop.poke(false.B)
        c.clock.step()
      }

      // Now drop (we simulate skip by shifting token left)
      for (i <- (fifoModel.length - 1) to 1 by -1)
        fifoModel(i) = fifoModel(i - 1)
      fifoModel(0) = false

      token = math.max(token - 1, 0)

      c.io.data_in.poke(false.B)
      c.io.insert.poke(false.B)
      c.io.drop.poke(true.B)
      c.clock.step()

      c.io.drop.poke(false.B)
      c.clock.step()

      c.io.data_out.expect(fifoModel(token).B)
    }
  }
}
