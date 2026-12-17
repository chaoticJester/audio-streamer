use std::net::UdpSocket;
use std::time::Duration;
use std::sync::Arc;
use std::sync::atomic::{AtomicBool, Ordering};
use cpal::traits::{DeviceTrait, HostTrait, StreamTrait};
use std::sync::mpsc;


fn f32_to_i16(sample: f32) -> i16 {
    let clamped_smp = sample.clamp(-1.0, 1.0);
    let result = (clamped_smp * 32767.0).round() as i16;
    return result
}

pub fn stream(target: &str, flag: Arc<AtomicBool>) {
    let host = cpal::default_host();

    #[cfg(target_os = "windows")]
    let name = "Windows";
    #[cfg(target_os = "windows")]
    let device = host.default_output_device().expect("cannot find any output devices");
    #[cfg(target_os = "windows")]
    let config = device.default_output_config().expect("no device_config");

    #[cfg(target_os = "linux")]
    let name = "Linux";
    #[cfg(target_os = "linux")]
    let device = host.default_input_device().expect("cannot find any input devices");
    #[cfg(target_os = "linux")]
    let config = device.default_input_config().expect("no device_config");
    
    println!("{name}");   
    println!("{}, {}, {:?}", config.sample_rate(), config.channels(), config.sample_format());

    let socket = UdpSocket::bind("0.0.0.0:0").expect("the address is not bind.");
    let mut pending = Vec::new();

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
    
    let input_stream = device.build_input_stream(
        stream_config,     
        data_callback,     
        error_callback,    
        None,              
    ).expect("...");

    input_stream.play().expect("fail to play streamed audio");

    while !flag.load(Ordering::Relaxed) {
        match rx.recv_timeout(Duration::from_millis(100)) {
            Ok(chunk) => {
                pending.extend_from_slice(&chunk);  
                
                while pending.len() >= 960 {
                    let mut frame_bytes_vec = Vec::new();
                    let frame: Vec<i16> = pending.drain(..960).collect();
                    for x in &frame {
                        let bytes = x.to_le_bytes();
                        frame_bytes_vec.extend_from_slice(&bytes);
                    }
        
                    socket.send_to(&frame_bytes_vec, target).expect("the frames are not sent");
                }
            }
            Err(_) => {
                // Timeout
            }
        }
    }
}
