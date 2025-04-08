package ulpi

import chisel3._
import chisel3.util._

class UlpiBlackBox(dataWidth: Int) extends BlackBox with HasBlackBoxResource {
    //require(dataWidth == 8 || dataWidth == 16, "UTMI data width must be 8 or 16 bits")
    require(dataWidth == 4 || dataWidth == 8, "ULPI data must be 4 or 8 bits wide")
    
    val io = IO(new Bundle {
        val clk = Input(Clock()) // 60 MHz

        val ulpi_data_out = Output(UInt(dataWidth.W))
        val ulpi_data_in = Input(UInt(dataWidth.W))

        val ulpi_dir = Output(Bool())
        val ulpi_stp = Input(Bool())
        val ulpi_nxt = Output(Bool())
        
        val tx_valid = Input(Bool())
        val tx_ready = Output(Bool())
        val tx_data = Input(UInt(dataWidth.W))
        
        val rx_valid = Output(Bool())
        val rx_ready = Input(Bool())
        val rx_data = Output(UInt(dataWidth.W))
    })

}

class UlpiPHY()
    extends Module {
  val io = IO(new Bundle {
    val clk = Input(Clock()) // 60 MHz

    val ulpi_data_out = Output(UInt(dataWidth.W))
    val ulpi_data_in = Input(UInt(dataWidth.W))
    
    val ulpi_dir = Output(Bool())
    val ulpi_stp = Input(Bool())
    val ulpi_nxt = Output(Bool())
    
    val tx_valid = Input(Bool())
    val tx_ready = Output(Bool())
    val tx_data = Input(UInt(dataWidth.W))
    
    val rx_valid = Output(Bool())
    val rx_ready = Input(Bool())
    val rx_data = Output(UInt(dataWidth.W))
  })

  ...
}
