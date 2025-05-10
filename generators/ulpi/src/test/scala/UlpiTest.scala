package utm

import chisel3._
import chiseltest._
import org.scalatest.funspec.AnyFunSpec
//import chiseltest.experimental.TestOptionBuilder._
import chiseltest.simulator.WriteVcdAnnotation

class UlpiPHYTester extends AnyFunSpec with ChiselScalatestTester {
  import UlpiPHY.State
  import UlpiPHY.State._

  describe("UlpiPHY") {

    it("Reads and writes to a scratch register") {

      test(new UlpiPHY(8)).withAnnotations(Seq(WriteVcdAnnotation)) { phy =>
        phy.io.DEBUG.expect(Idle)
        phy.clock.step(1)

        phy.io.DEBUG.expect(Idle)
        phy.io.dir.expect(0)
        phy.io.data_in.poke(0x90) // b1001_0000: Write to the scratch register.
        phy.clock.step(1)

        phy.io.DEBUG.expect(RegPut)
        phy.io.dir.expect(0)
        phy.io.data_in.poke(0xDE)
        phy.clock.step(1)

        phy.io.data_in.poke(0xD0) // b1101_0000: Read from the scratch register.
        phy.clock.step(1)
        
        //phy.io.dir.expect(1)
        phy.clock.step(1)// Turnaround.

        phy.io.dir.expect(0) 
        phy.io.DEBUG.expect(RegGet)
        phy.io.data_out.expect(0xDE)
      }
    }

    it("Correctly transmits RX packets") {

      test(new UlpiPHY(8)) { phy =>
        phy.io.stp.poke(0)
        phy.io.DEBUG.expect(Idle)
        phy.io.dir.expect(0)
        phy.clock.step(1)

        phy.io.rx_active.poke(1)
        phy.io.dir.expect(1)
        phy.clock.step(1)

        phy.io.DEBUG.expect(RxCmd)
        phy.io.dir.expect(1)
        phy.io.rx_data.poke(0x00) // This is immaterial.
        phy.clock.step(1)

        phy.io.DEBUG.expect(RxData)
        phy.io.rx_valid.poke(1)
        phy.io.rx_data.poke(0xAB) // b1101_0000: Read from the scratch register.
        phy.io.data_out.expect(0xAB)
        phy.clock.step(1)

        phy.io.DEBUG.expect(RxData)
        phy.io.rx_data.poke(0xCD) // b1101_0000: Read from the scratch register.
        phy.io.data_out.expect(0xCD)
        phy.clock.step(1)

        phy.io.rx_valid.poke(0)
        phy.io.rx_active.poke(0)
        phy.io.dir.expect(0)
        phy.clock.step(1)

        phy.io.DEBUG.expect(Idle)
      }
    }

    it("RX aborted by TX") {

      test(new UlpiPHY(8)) { phy =>
        phy.io.stp.poke(0)
        phy.io.DEBUG.expect(Idle)
        phy.io.dir.expect(0)
        phy.clock.step(1)

        phy.io.rx_active.poke(1)
        phy.io.dir.expect(1)
        phy.clock.step(1)

        phy.io.DEBUG.expect(RxCmd)
        phy.io.dir.expect(1)
        phy.io.rx_data.poke(0x00) // This is immaterial.
        phy.clock.step(1)

        phy.io.DEBUG.expect(RxData)
        phy.io.rx_valid.poke(1)
        phy.io.rx_data.poke(0xAB) // b1101_0000: Read from the scratch register.
        phy.io.data_out.expect(0xAB)
        phy.clock.step(1)

        phy.io.DEBUG.expect(RxData)
        phy.io.rx_data.poke(0x1D) // b1101_0000: Read from the scratch register.
        phy.io.data_out.expect(0x1D)
        phy.io.stp.poke(1)
        phy.clock.step(1)

        phy.io.DEBUG.expect(Turnaround)
        phy.io.stp.poke(0)
        phy.io.dir.expect(0)
        phy.clock.step(1)

        phy.io.data_in.poke(0x4E)
        phy.io.DEBUG.expect(TxCmd)
        phy.io.tx_ready.poke(0)
        phy.io.tx_valid.expect(1)
        phy.io.dir.expect(0)
        phy.io.tx_data.expect(0x4E)
        phy.io.nxt.expect(0)
        phy.clock.step(1)

        phy.io.DEBUG.expect(TxData)
        phy.io.tx_ready.poke(1)
        phy.io.tx_valid.expect(1)
        phy.io.tx_data.expect(0x4E)
        phy.io.dir.expect(0)
        phy.clock.step(1)

        phy.io.stp.poke(1)
        phy.io.tx_valid.expect(0)
        phy.io.tx_eop.expect(1)
        phy.io.dir.expect(0)
        phy.io.rx_active.poke(0)
        phy.clock.step(1)

        phy.io.dir.expect(0)
        phy.io.nxt.expect(0)
        phy.io.tx_eop.expect(0)
        phy.io.tx_valid.expect(0)
      }
    }

    it("Low Power Mode") {

      test(new UlpiPHY(8)) { phy =>
        phy.io.DEBUG.expect(Idle)
        phy.clock.step(1)

        phy.io.DEBUG.expect(Idle)
        phy.io.dir.expect(0)
        phy.io.data_in.poke(0x84) // b1001_0000: Write to the scratch register.
        phy.clock.step(1)

        phy.io.DEBUG.expect(RegPut)
        phy.io.dir.expect(0)
        phy.io.data_in.poke(0x00)
        phy.clock.step(1)

        phy.io.dir.expect(1)
        phy.clock.step(1) // Technically turnaround.

        phy.io.DEBUG.expect(LowPower)
        phy.io.dir.expect(1)
        // phy.io.clk.expect(0) Cannot check this, because Chisel sim does not support latches.
        phy.clock.step(5)

        phy.io.DEBUG.expect(LowPower)

        phy.io.stp.poke(1)
        phy.io.dir.expect(1)
        phy.clock.step(3)

        phy.io.DEBUG.expect(LowPower)

        phy.io.stp.poke(0)
        phy.io.dir.expect(1)
        phy.clock.step(1)

        phy.io.DEBUG.expect(LowPower)

        phy.io.stp.poke(1)
        phy.io.dir.expect(1)
        phy.clock.step(3)

        phy.io.DEBUG.expect(LowPower)

        phy.io.stp.poke(0)
        phy.io.dir.expect(1)
        phy.clock.step(1)

        phy.io.DEBUG.expect(LowPower)

        phy.io.stp.poke(1)
        phy.io.dir.expect(1)
        phy.clock.step(4)

        phy.io.DEBUG.expect(LowPower)

        phy.io.stp.poke(0)
        phy.io.dir.expect(1)
        phy.clock.step(1)

        phy.io.DEBUG.expect(LowPower)

        phy.io.stp.poke(1)
        phy.io.dir.expect(1)
        phy.clock.step(6)

        phy.io.DEBUG.expect(Idle)
        phy.io.dir.expect(0)
      }
    }

    it("Bad stp") {

      test(new UlpiPHY(8)) { phy =>
        phy.io.stp.poke(0)
        phy.io.DEBUG.expect(Idle)
        phy.io.dir.expect(0)
        phy.clock.step(1)

        phy.io.rx_active.poke(1)
        phy.io.dir.expect(1)
        phy.clock.step(1)

        phy.io.DEBUG.expect(RxCmd)
        phy.io.dir.expect(1)
        phy.io.rx_data.poke(0x00)
        phy.clock.step(1)

        phy.io.DEBUG.expect(RxData)
        phy.io.rx_valid.poke(1)
        phy.io.rx_data.poke(0xAB) // b1101_0000: Read from the scratch register.
        phy.io.data_out.expect(0xAB)
        phy.clock.step(1)

        phy.io.DEBUG.expect(RxData)
        phy.io.rx_data.poke(0x1D) // b1101_0000: Read from the scratch register.
        phy.io.data_out.expect(0x1D)
        phy.io.stp.poke(1)
        phy.io.dir.expect(1)
        phy.clock.step(1)

        phy.io.DEBUG.expect(Turnaround)
        phy.io.stp.poke(0)
        phy.clock.step(1)

        phy.io.data_in.poke(0x00)
        phy.io.DEBUG.expect(TxCmd)
        phy.io.tx_ready.poke(1)
        phy.io.tx_valid.expect(0)
        phy.io.nxt.expect(0)
        phy.io.dir.expect(0)
        phy.clock.step(1)

        phy.io.dir.expect(1)
        phy.io.DEBUG.expect(Turnaround)
        phy.clock.step(1)

        phy.io.DEBUG.expect(RxCmd)
      }
    }
  }
}