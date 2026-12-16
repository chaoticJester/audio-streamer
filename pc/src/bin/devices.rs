use cpal::traits::{DeviceTrait, HostTrait, StreamTrait};
use std::sync::Arc;
use std::{thread, time};
use std::sync::atomic::{AtomicUsize, Ordering};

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
    let counter = Arc::new(AtomicUsize::new(0));
    let counter_clone =  counter.clone();
    let data_callback = move |data: &[f32], _info: &cpal::InputCallbackInfo| {
       counter_clone.fetch_add(data.len(), Ordering::Relaxed);
    };
    let error_callback = |err| eprintln!("stream error: {err}");
    
    let stream = device.build_input_stream(
        stream_config,     
        data_callback,     
        error_callback,    
        None,              
    ).expect("...");

    stream.play().expect("fail to play streamed audio");

    let one_sec = time::Duration::from_secs(1);
    
    loop {
        thread::sleep(one_sec);
        let buffer = counter.swap(0, Ordering::Relaxed);
        println!("{}", buffer);
    }
}