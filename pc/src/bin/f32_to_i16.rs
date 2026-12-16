fn f32_to_i16(sample: f32) -> i16 {
    let clamped_smp = sample.clamp(-1.0, 1.0);
    let result = (clamped_smp * 32767.0).round() as i16;
    return result
}

fn main() {
    assert_eq!(f32_to_i16(0.0), 0);
    assert_eq!(f32_to_i16(0.5), 16384);
    assert_eq!(f32_to_i16(1.0), 32767);
    assert_eq!(f32_to_i16(-1.0), -32767);
    assert_eq!(f32_to_i16(1.3), 32767);
    assert_eq!(f32_to_i16(-2.0), -32767);
}