package utm

import chisel3._
import chiseltest._
import org.scalatest.funspec.AnyFunSpec

class FullTester extends AnyFunSpec with ChiselScalatestTester {
  import UlpiPHY.State
  import UlpiPHY.State._

  describe("FullTester") {

    it("Transfers 64 bytes in and then 64 bytes out") {

      test(new UlpiPHY(8)) { phy =>
        import UlpiPHY.State._
        phy.io.stp.poke(0)
        phy.clock.step()

        // Start packet
        phy.io.rx_active.poke(1)
        phy.clock.step()

        phy.io.rx_data.poke(0x00)
        phy.clock.step()

        for (i <- 0 until 64) {
          phy.io.rx_valid.poke(1)
          phy.io.rx_data.poke(i)        
          phy.clock.step()
        }

        phy.io.rx_valid.poke(0)
        phy.io.rx_active.poke(0)
        phy.clock.step()

        phy.io.stp.poke(1)
        phy.clock.step()
        phy.io.stp.poke(0)
        phy.clock.step()

        phy.io.data_in.poke(0x40)     
        phy.clock.step()
        phy.io.tx_ready.poke(1)
        phy.clock.step()

        for (i <- 0 until 64) {
          phy.io.data_in.poke(i)
          phy.clock.step()
        }

        phy.io.stp.poke(1)
        phy.clock.step()
        phy.io.stp.poke(0)
        phy.clock.step()

      }
    }
  }
}
