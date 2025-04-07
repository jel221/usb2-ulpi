import chisel3._
import chisel3.util._
import org.chipsalliance.cde.config.{Parameters, Field, Config}
import freechips.rocketchip.diplomacy._
import freechips.rocketchip.regmapper._
import freechips.rocketchip.subsystem._
import freechips.rocketchip.tilelink._

class UtmiBlackBox(dataWidth: Int) extends BlackBox with HasBlackBoxResource {
    // require(dataWidth == 8 || dataWidth == 16, "UTMI data width must be 8 or 16 bits")
    val io = IO(new Bundle {
        val clk = Input(Clock())

        // USB 2.0 Transceiver Macrocell Interface (UTMI) Specification
        // Intel, 2001, page 17-18

        /* transmit interface */
        val tx_valid = Input(Bool())
        // val tx_validh = Input(Bool())
        val tx_ready = Output(Bool())
        val tx_data = Input(UInt(dataWidth.W)) // DataIn [0-7], [8-15]
        
        /* receive interface */
        val rx_valid = Output(Bool())
        // val rx_validh = Output(Bool())
        // val rx_active = Output(Bool())
        // val rx_error = Output(Bool())
        val rx_data = Output(UInt(dataWidth.W)) // DataOut [0-7], [8-15]
    })

    //override val desiredName =
    //s"sram22_${numWords}x${dataWidth}m${muxRatio}w${maskGranularity}_macro"

    // TODO: Point to the verilog source file that is we just defined at
    // `generators/srambist/src/main/resources/vsrc/sram22_64x32m4w32_macro.v`.
    //
    // Instead of hardcoding the SRAM name, use `desiredName`.
}