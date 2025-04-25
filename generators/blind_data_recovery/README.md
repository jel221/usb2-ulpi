# RX AMD Blind Data Recovery Subsystem - USB 2.0 Project
 
 #### Contributors: Tushar Goyal and Yash Kodali
 
 ## Overview
 RX AMS
Blind Clock and Data Recovery (CDR) block for a USB 2.0 Hi-Speed PHY, operating at 480 Mbps. The design implements a digital oversampling strategy at 2.4 GHz (5x oversampling), enabling robust, blind data recovery without relying on tight phase alignment mechanisms. A novel Add-Drop FIFO (ADFIFO) is introduced to handle frequency offsets and jitter by dynamically inserting or removing bits to maintain data integrity. 

The recovered serial data stream from the AFE is deserialized into 8-bit parallel words and passed through an elastic FIFO for clock domain crossing before being handed off to the RX Logic block.
 
 ### Features
 - Oversampler 
 - Transition Detector
 - Bang Bang Phase Detector/Selector
 - AddDropFIFO
 - ElasticFIFO