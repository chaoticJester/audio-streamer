use cpal::traits::{DeviceTrait, HostTrait, StreamTrait};
use std::sync::mpsc;
use std::time::Instant;
use std::time::Duration;
use std::net::UdpSocket;


fn f32_to_i16(sample: f32) -> i16 {
    let clamped_smp = sample.clamp(-1.0, 1.0);
    let result = (clamped_smp * 32767.0).round() as i16;
    return result
}

fn main() {
    let host = cpal::default_host();
    let device = host.default_output_device().expect("cannot find any output devices");
    let config = device.default_output_config().expect("no device_config");
    let config_smp_rate = config.sample_rate();
    let channel_number = config.channels();
    let sample_format = config.sample_format();

    println!("{}", device);
    println!("{}, {}, {}", config_smp_rate, channel_number, sample_format);

    let stream_config = config.config();
    let (tx, rx) = mpsc::channel();  
    let data_callback = move |data: &[f32], _info: &cpal::InputCallbackInfo| {
        let mut data_buf = Vec::new();
        for &s in data {
            data_buf.push(f32_to_i16(s));
        }
        let _ = tx.send(data_buf);  
    };
    let error_callback = |err| eprintln!("stream error: {err}");
    
    let stream = device.build_input_stream(
        stream_config,     
        data_callback,     
        error_callback,    
        None,              
    ).expect("...");

    stream.play().expect("fail to play streamed audio");
    let mut counter = 0;
    let mut last_report  = Instant::now();
    let socket = UdpSocket::bind("0.0.0.0:0").expect("the address is not bind.");
    let mut pending = Vec::new();
    
    loop {
        let chuck = rx.recv().expect("failed to recieve");
        pending.extend_from_slice(&chuck);
        
        if last_report.elapsed() >= Duration::from_secs(1) {
            println!("{}", counter);
            counter = 0;
            last_report = Instant::now();
        }
        
        while pending.len() >= 960 {
        
            let mut frame_bytes_vec = Vec::new();
                let frame: Vec<i16> = pending.drain(..960).collect();
                for x in &frame {
                    let bytes = x.to_le_bytes();
                    frame_bytes_vec.extend_from_slice(&bytes);
                }

            socket.send_to(&frame_bytes_vec, "100.123.163.31:50505").expect("the frames are not sent");
            counter += 1
        }
    }
}