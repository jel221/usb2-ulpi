The PLL collateral includes:
- pll_full.spice: Spice netlists for PLL
- pll_full.gds: Top-level layout for PLL
- pfd_charge_pump_divider_vco_without_passives.spice: Spice netlist for PLL without passives (for extraction purposes)
- pfd_charge_pump_divider_vco_without_passives.gds: Layout for PLL without passives (for extraction purposes)
- pll_full_test_schematic: Spice netlist for top-level PLL verification just schematic
- pll_full_test_extraction: Spice netlist for top-level PLL verification with extracted DSPF file (slightly different capacitor value due to additional parasitics)
- pfd_charge_pump_divider_vco_without_passives.dspf: Extracted DSPF file for pfd_charge_pump_divider_vco_without_passives.gds layout
- pfd_charge_pump_divider_vco_without_passives.lef: LEF file for pfd_charge_pump_divider_vco_without_passives cell (passives have issues with Abstract)
