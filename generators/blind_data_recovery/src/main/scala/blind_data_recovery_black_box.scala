package blind_data_recovery

import chisel3._
import chisel3.util._

// DELETE THIS FILE EVENTUALLY, INTEGRATION WILL ADD IT
class BlindDataRecoveryBlackBox extends BlackBox with HasBlackBoxResource {
  val io = IO(new Bundle {
    // val clock    = Input(Clock())
    // val data_in  = Input(Bool())
    // val reset    = Input(Bool())
    // val data_out = Output(Bool())

    // This is the clock used to sample the serial input at high speed.
    // This should be 2.4 GHz because of the 5× oversampling.
    val serial_clk = Input(Clock())
    
    // This is the clock used for downstream logic that consumes deserialized bytes.
    // The Elastic FIFO will bridge data from serial_clk to this domain.
    val logic_clk = Input(Clock())

    // Reset signal
    val reset = Input(Bool())

    // The serial data stream from the AFE
    val data_in = Input(Bool())

    // Whether or not the data_out contains a valid value
    val out_valid = Output(Bool())

    // The output or deserialized data
    val data_out = Output(Bool())
  })
  
  addResource("generators/usb2/src/main/resources/vsrc/bdr_stub.v")

}
