use cpal::traits::{HostTrait, DeviceTrait};

fn main() {
    let host = cpal::default_host();
    let device = host.default_output_device().expect("cannot find any output devices");
    let config = device.default_output_config().expect("no device_config");
    let config_smp_rate = config.sample_rate();
    let channel_number = config.channels();
    let sample_format = config.sample_format();

    println!("{}", device);
    println!("{}, {}, {}", config_smp_rate, channel_number, sample_format);
}