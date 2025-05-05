module TristateBus (
    input        oe,      
    input  [7:0] data_out, 
    output [7:0] data_in,  
    inout  [7:0] bus       
);

    // Drive the bus when output-enable is active
    assign bus = oe ? data_out : 8'bz;

    // Always read from the bus
    assign data_in = bus;

endmodule