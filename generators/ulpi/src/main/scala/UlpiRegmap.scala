package utm

import chisel3._
import chisel3.util._
import chisel3.util.{switch, is}

class UlpiRegmapIO extends Bundle {
    val clk = Input(Clock()) // 60 MHz
    val rst = Input(Bool())
    val rst_suspend = Input(Bool())
    val interrupt = Output(Bool())

    val en_r = Input(Bool()) // Read
    val en_w = Input(Bool()) // Write (write, set, clear)
    val addr = Input(UInt(16.W))
    val dataIn = Input(UInt(8.W))
    val dataOut = Output(UInt(8.W))
    
    val host_disconnect = Input(Bool())
    val vbus_valid      = Input(Bool())
    val sess_valid      = Input(Bool())
    val sess_end        = Input(Bool())
    val ld_dig          = Input(Bool())
}

class UlpiRegmap(vendorID: Int, productID: Int)
    extends Module {

  val io = IO(new UlpiRegmapIO)
  val info = IO(new UlpiRegmapInfo)

  object Address {
    val VendorIDLow       = 0x00.U(16.W)
    val VendorIDHigh      = 0x01.U(16.W)
    val ProductIDLow      = 0x02.U(16.W)
    val ProductIDHigh     = 0x03.U(16.W)
    val FunctionControl   = Seq(0x04.U(16.W), 0x05.U(16.W), 0x06.U(16.W))
    val InterfaceControl  = Seq(0x07.U(16.W), 0x08.U(16.W), 0x09.U(16.W))
    val OTGControl        = Seq(0x0A.U(16.W), 0x0B.U(16.W), 0x0C.U(16.W))
    val USBIntEnRising    = Seq(0x0D.U(16.W), 0x0E.U(16.W), 0x0F.U(16.W))
    val USBIntEnFalling   = Seq(0x10.U(16.W), 0x11.U(16.W), 0x12.U(16.W))
    val USBIntStatus      = 0x13.U(16.W)
    val USBIntLatch       = 0x14.U(16.W)
    val Debug             = 0x15.U(16.W)
    val ScratchRegister   = Seq(0x16.U(16.W), 0x17.U(16.W), 0x18.U(16.W))
  }

  /* Register declarations START */
  val vendor_id           = RegInit(vendorID.U(16.W))
  val product_id          = RegInit(productID.U(16.W))
  val function            = RegInit(0x41.U(8.W)) //01000001
  val interface           = RegInit(0x3.U(8.W)) // 0110
  val otg                 = RegInit(0.U(8.W))
  val intr_enable_rising  = RegInit(0x1F.U(8.W))
  val intr_enable_falling = RegInit(0x1F.U(8.W))
  val debug               = RegInit(0.U(8.W))
  val scratch             = RegInit(0.U(8.W))
  val reserved            = RegInit(0.U(8.W))
  val vendor              = RegInit(0.U(8.W))
  val scratch_extended    = RegInit(0.U(8.W))

  /* USB Interrupt control. */
  val intr_control    = Module(new USBInterruptControl())
  intr_control.io.clk := io.clk
  intr_control.io.rst := io.rst
  intr_control.io.host_disconnect := io.host_disconnect
  intr_control.io.vbus_valid      := io.vbus_valid
  intr_control.io.sess_valid      := io.sess_valid
  intr_control.io.sess_end        := io.sess_end  
  intr_control.io.ld_dig          := io.ld_dig
  intr_control.io.host_disconnect_rise := intr_enable_rising(0)
  intr_control.io.vbus_valid_rise      := intr_enable_rising(1)
  intr_control.io.sess_valid_rise      := intr_enable_rising(2)
  intr_control.io.sess_end_rise        := intr_enable_rising(3)
  intr_control.io.ld_dig_rise          := intr_enable_rising(4)
  intr_control.io.host_disconnect_fall := intr_enable_falling(0)
  intr_control.io.vbus_valid_fall      := intr_enable_falling(1)
  intr_control.io.sess_valid_fall      := intr_enable_falling(2)
  intr_control.io.sess_end_fall        := intr_enable_falling(3)
  intr_control.io.ld_dig_fall          := intr_enable_falling(4)


  val host_disconnect_latch = Module(new DLatchBlackBox)
  val vbus_valid_latch      = Module(new DLatchBlackBox)
  val sess_valid_latch      = Module(new DLatchBlackBox)
  val sess_end_latch        = Module(new DLatchBlackBox)
  val ld_dig_latch          = Module(new DLatchBlackBox)
  val reserved_0_latch      = Module(new DLatchBlackBox)
  val reserved_1_latch      = Module(new DLatchBlackBox)
  val reserved_2_latch      = Module(new DLatchBlackBox)


  val latches = Seq(
    host_disconnect_latch,
    vbus_valid_latch,
    sess_valid_latch,
    sess_end_latch,
    ld_dig_latch,
    reserved_0_latch,
    reserved_1_latch,
    reserved_2_latch
  )

  val dInputs = Seq(
    io.host_disconnect,
    io.vbus_valid,
    io.sess_valid,
    io.sess_end,
    io.ld_dig,
    0.U,
    0.U,
    0.U         
  )

  val intr_event = Seq(
    intr_control.io.host_disconnect_rise_intr || intr_control.io.host_disconnect_fall_intr,
    intr_control.io.vbus_valid_rise_intr      || intr_control.io.vbus_valid_fall_intr,
    intr_control.io.sess_valid_rise_intr      || intr_control.io.sess_valid_fall_intr,    
    intr_control.io.sess_end_rise_intr        || intr_control.io.sess_end_fall_intr,       
    intr_control.io.ld_dig_rise_intr          || intr_control.io.ld_dig_fall_intr,
    0.U,
    0.U,
    0.U              
  )

  for ((latch, dVal) <- latches zip dInputs) {
    when (io.rst) {
        latch.io.d := 0.U
    }
    .otherwise {
        latch.io.d := dVal
    }
  }

  for ((latch, en) <- latches zip intr_event) {
    latch.io.en := en
  }

  val intr_latch: Vec[Bool] = VecInit(latches.map(_.io.q))

  info.xcvr_select  := function(1, 0)
  info.term_select  := function(2)
  info.op_mode      := function(4, 3)
  info.utm_reset    := function(5)
  info.suspend_m    := function(6)

  info.ld_pullup    := otg(0)
  info.dp_pulldown  := otg(1)
  info.dm_pulldown  := otg(2)
  info.dischrg_vbus := otg(3)
  info.chrg_vbus    := otg(4)
  info.drv_vbus     := otg(5)
  info.drv_vbus_external := otg(6)
  // ExternalVbusIndicator is optional.
  
  val high_bits_mask = 0.U(3.W)

  val data_out_r = Reg(UInt(8.W))
  val data_out_r1 = RegNext(data_out_r)
  io.dataOut := data_out_r1

  when(io.en_r) {
    switch(io.addr) {
      is(Address.VendorIDLow)   { data_out_r := vendor_id(7, 0)   }
      is(Address.VendorIDHigh)  { data_out_r := vendor_id(15, 8)  }
      is(Address.ProductIDLow)  { data_out_r := product_id(7, 0)  }
      is(Address.ProductIDHigh) { data_out_r := product_id(15, 8) }
      
      // Function Control registers
      is(Address.FunctionControl(0)) { data_out_r := function }
      is(Address.FunctionControl(1)) { data_out_r := function }
      is(Address.FunctionControl(2)) { data_out_r := function }
      
      // Interface Control registers
      is(Address.InterfaceControl(0)) { data_out_r := interface }
      is(Address.InterfaceControl(1)) { data_out_r := interface }
      is(Address.InterfaceControl(2)) { data_out_r := interface }
      
      // OTG Control registers
      is(Address.OTGControl(0)) { data_out_r := otg }
      is(Address.OTGControl(1)) { data_out_r := otg }
      is(Address.OTGControl(2)) { data_out_r := otg }
      
      // USB Interrupt Enable Rising registers
      is(Address.USBIntEnRising(0)) { data_out_r := intr_enable_rising }
      is(Address.USBIntEnRising(1)) { data_out_r := intr_enable_rising }
      is(Address.USBIntEnRising(2)) { data_out_r := intr_enable_rising }
      
      // USB Interrupt Enable Falling registers
      is(Address.USBIntEnFalling(0)) { data_out_r := intr_enable_falling }
      is(Address.USBIntEnFalling(1)) { data_out_r := intr_enable_falling }
      is(Address.USBIntEnFalling(2)) { data_out_r := intr_enable_falling }
      
      is(Address.USBIntStatus) { data_out_r := Cat(high_bits_mask, io.ld_dig, io.sess_end, io.vbus_valid, io.host_disconnect) }
      is(Address.USBIntLatch)  { data_out_r := intr_latch.asUInt }
      is(Address.Debug)        { data_out_r := debug }
      
      // Scratch registers
      is(Address.ScratchRegister(0)) { data_out_r := scratch }
      is(Address.ScratchRegister(1)) { data_out_r := scratch }
      is(Address.ScratchRegister(2)) { data_out_r := scratch }
    }
  }
  .elsewhen(io.en_w) {
    switch(io.addr) {
      // Function Control registers
      is(Address.FunctionControl(0)) { function := io.dataIn }
      is(Address.FunctionControl(1)) { function := function | io.dataIn }
      is(Address.FunctionControl(2)) { function := 0x41.U }
      
      // Interface Control registers
      is(Address.InterfaceControl(0)) { interface := io.dataIn }
      is(Address.InterfaceControl(1)) { interface := interface | io.dataIn }
      is(Address.InterfaceControl(2)) { interface := 0x3.U }
      
      // OTG Control registers
      is(Address.OTGControl(0)) { otg := io.dataIn }
      is(Address.OTGControl(1)) { otg := otg | io.dataIn }
      is(Address.OTGControl(2)) { otg := 0.U }
      
      // USB Interrupt Enable Rising registers
      is(Address.USBIntEnRising(0)) { intr_enable_rising := io.dataIn }
      is(Address.USBIntEnRising(1)) { intr_enable_rising := io.dataIn }
      is(Address.USBIntEnRising(2)) { intr_enable_rising := 0x1F.U }
      
      // USB Interrupt Enable Falling registers
      is(Address.USBIntEnFalling(0)) { intr_enable_falling := io.dataIn }
      is(Address.USBIntEnFalling(1)) { intr_enable_falling := intr_enable_falling | io.dataIn }
      is(Address.USBIntEnFalling(2)) { intr_enable_falling := 0x1F.U }
      
      // Scratch registers
      is(Address.ScratchRegister(0)) { scratch := io.dataIn }
      is(Address.ScratchRegister(1)) { scratch := scratch | io.dataIn }
      is(Address.ScratchRegister(2)) { scratch := 0.U }
    }
  }.elsewhen(io.rst_suspend) {
    function := function | "b01000000".U  // Reset SuspendM.
  }

  io.interrupt := intr_control.io.interrupt
}
