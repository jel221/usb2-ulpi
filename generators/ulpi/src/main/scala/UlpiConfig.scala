package utm

import chisel3._
import chisel3.util._
import org.chipsalliance.cde.config.{Parameters, Field, Config}
import freechips.rocketchip.diplomacy._
import freechips.rocketchip.regmapper._
import freechips.rocketchip.subsystem._
import freechips.rocketchip.tilelink._
import chisel3.experimental.Analog


class UlpiBlackBox(dataWidth: Int) extends BlackBox with HasBlackBoxResource {
  //require(dataWidth == 8 || dataWidth == 16, "UTMI data width must be 8 or 16 bits")
  require(dataWidth == 8, "This interface does not support 4 or 16-bit operations.")
    
  val io = IO(new Bundle {
    val clk = Input(Clock()) // 60 MHz
    val rst = Input(Reset())

    val ulpi_data = Analog(dataWidth.W)
    
    val ulpi_dir = Output(Bool())
    val ulpi_stp = Input(Bool())
    val ulpi_nxt = Output(Bool())
    
    val tx_valid = Output(Bool())
    val tx_ready = Input(Bool())
    val tx_data = Output(UInt(dataWidth.W))
    val tx_eop = Output(Bool())
    
    val rx_valid = Input(Bool())
    val rx_ready = Output(Bool())
    val rx_data = Input(UInt(dataWidth.W))
    val rx_active = Input(Bool())
    val rx_error = Input(Bool())
    val rx_linestate = Input(UInt(2.W))
  })
}

trait UtmTopIO extends Bundle {}

trait UtmTop extends HasRegMap {
  val dataWidth: Int = 8
  val io: UtmTopIO
  val reset: Reset

  val utmReset = Wire(Reset());
  val stp_pulse = RegInit(false.B)

  val utm = withReset(utmReset) {
    Module(new UlpiPHY(dataWidth))
  }

  val bus = Module(new TristateBusBlackBox(dataWidth))
  val ulpi = IO(Flipped(new UlpiIO(dataWidth)))
  
  ulpi.data <> bus.io

  bus.io.bus <> ulpi.data.bus
  utm.io.rst := utmReset

  ulpi.clk := utm.io.ulpi.clk
  ulpi.dir := utm.io.ulpi.dir
  utm.io.ulpi.stp := ulpi.stp
  ulpi.nxt := utm.io.ulpi.nxt
  
  bus.io.oe := !ulpi.dir

  regmap(
    0x00 -> Seq(
      RegField.w(1, ulpi.stp)
    ),
    0x04 -> Seq(
      RegField.r(8, bus.io.data_in)
    ),
    0x08 -> Seq(
      RegField.w(8, bus.io.data_out)
    ),
    0x0C-> Seq(
      RegField.r(1, ulpi.dir)
    ),
    0x10 -> Seq(
      RegField.r(1, ulpi.nxt)
    ),
  )
}

class UtmTL(params: UtmParams, beatBytes: Int)(implicit p: Parameters)
  extends TLRegisterRouter(
    params.address, "utm", Seq("eecs251b,utm"),
    beatBytes = beatBytes)(
      new TLRegBundle(params, _) with UtmTopIO)(
      new TLRegModule(params, _, _) with UtmTop)

case class UtmParams(
  address: BigInt = 0x8000,
)

case object UtmKey extends Field[Option[UtmParams]](None)


trait CanHavePeripheryUtm { this: BaseSubsystem =>
  private val portName = "utm"

  val utm = p(UtmKey) match {
    case Some(params) => {
      val utm = LazyModule(new UtmTL(params, pbus.beatBytes)(p))
      pbus.coupleTo(portName) { utm.node := TLFragmenter(pbus.beatBytes, pbus.blockBytes) := _ }
      Some(utm)
    }
    case None => None
  }
}

trait CanHavePeripheryUtmImp extends LazyModuleImp {
  val outer: CanHavePeripheryUtm
}

class WithUtm(params: UtmParams) extends Config((site, here, up) => {
  // Store the parameters in the configuration under `UtmKey`.
  case UtmKey => Some(params)
})
