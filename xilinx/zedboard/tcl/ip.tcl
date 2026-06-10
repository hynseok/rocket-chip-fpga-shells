# zedboard block design generation
set zedboard_scriptdir [file dirname [info script]]

# Generate the block design
source [file join $zedboard_scriptdir "zedboard_bd.tcl"]

# Generate and add the wrapper
make_wrapper -files [get_files [current_bd_design].bd] -top -import

# Set global synthesis for the block design
set_property synth_checkpoint_mode None [get_files [current_bd_design].bd]

# Generate target for block design
generate_target all [get_files [current_bd_design].bd]
