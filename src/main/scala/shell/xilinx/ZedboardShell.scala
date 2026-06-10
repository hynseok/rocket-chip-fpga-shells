package sifive.fpgashells.shell.xilinx

import chisel3._
import org.chipsalliance.cde.config._
import freechips.rocketchip.diplomacy._
import freechips.rocketchip.prci._
import sifive.fpgashells.clocks._
import sifive.fpgashells.shell._
import sifive.fpgashells.ip.xilinx._

abstract class ZedboardShellBasicOverlays()(implicit p: Parameters) extends Series7Shell {
  // PLL reset causes
  val pllReset = InModuleBody { Wire(Bool()) }

  val zynq = Overlay(Zynq7000OverlayKey, new Zynq7000DesignShellPlacer(this, Zynq7000ShellInput()))
  
  // Zynq-7000 PS outputs a clock, we don't need a separate sys_clock overlay
}

class ZedboardShell()(implicit p: Parameters) extends ZedboardShellBasicOverlays {
  
  val topDesign = LazyModule(p(DesignKey)(designParameters))

  // Since we need to bypass the standard sys_clock IBUF, let's override it or just not use the standard `sys_clock`
  // and instead use `zynq` overlay's `ps_clkNode`.
  // Wait, if `designParameters(ClockInputOverlayKey)` is unused, it will try to place `sys_clock`.
  // Let's just consume it.
  designParameters(ClockInputOverlayKey).foreach { unused =>
    val source = unused.place(ClockInputDesignInput()).overlayOutput.node
    val sink = ClockSinkNode(Seq(ClockSinkParameters()))
    sink := source
  }

  override lazy val module = new LazyRawModuleImp(this) {
    val reset = IO(Input(Bool()))

    // For Zedboard, PL reset button is BTN9 (P16 for ZedBoard)
    xdc.addPackagePin(reset, "P16")
    xdc.addIOStandard(reset, "LVCMOS33")

    val reset_ibuf = Module(new IBUF)
    reset_ibuf.io.I := reset

    val ps_clk = zynq.get() match {
      case Some(x: Zynq7000PlacedOverlay) => x.ps_clkNode.out.head._1.clock
      case _ => false.B.asClock // dummy clock fallback
    }

    val powerOnReset: Bool = PowerOnResetFPGAOnly(ps_clk)
    sdc.addAsyncPath(Seq(powerOnReset))

    val ps_reset_n = zynq.get() match {
      case Some(x: Zynq7000PlacedOverlay) => !x.ps_clkNode.out.head._1.reset.asBool
      case _ => false.B
    }

    pllReset := (reset_ibuf.io.O || powerOnReset || !ps_reset_n)
  }
}
