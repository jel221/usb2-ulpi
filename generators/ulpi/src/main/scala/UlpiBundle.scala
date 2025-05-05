package utm

import chisel3._
import chisel3.util._

class UlpiRegmapInfo extends Bundle {
  val xcvr_select  = Output(UInt(2.W))
  val term_select  = Output(Bool())
  val op_mode      = Output(UInt(2.W))
  val utm_reset    = Output(Reset())
  val suspend_m    = Output(Bool())
  val ld_pullup    = Output(Bool())
  val dp_pulldown  = Output(Bool())
  val dm_pulldown  = Output(Bool())
  val dischrg_vbus = Output(Bool())
  val chrg_vbus    = Output(Bool())
  val drv_vbus     = Output(Bool())
  val drv_vbus_external = Output(Bool())
  // UseExternalVbusIndicator is optional.
}

/* These are features not implemented by other blocks,
                   or implemented by blocks not present in the project. */
class UlpiUnimplementedIO extends Bundle {
    val xcvr_select         = Output(UInt(2.W))
    val term_select         = Output(Bool())

    val dp_pulldown         = Output(Bool())
    val dm_pulldown         = Output(Bool())
    val drv_vbus            = Output(Bool())
    val chrg_vbus           = Output(Bool()) 
    val dischrg_vbus        = Output(Bool())

    val fs_ls_serial_mode   = Output(Bool())         
    val tx_enable_n         = Output(Bool())     
    val tx_se0              = Output(Bool())   

    // Not supported in ULPI. See Section 3.8.5.6 in ULPI specifications 1.1
    val tx_bitsuff_enable   = Output(Bool())

    val drv_vbus_external   = Output(Bool())

    val ld_pullup           = Input(Bool())
 
    val rx_dp               = Input(Bool())    
    val rx_dm               = Input(Bool())   
    val rx_rcv              = Input(Bool())    

    // UseExternalVbusIndicator is optional. See Section 3.8.7.3
    // val vbus_valid_external = Input(Bool())
}
