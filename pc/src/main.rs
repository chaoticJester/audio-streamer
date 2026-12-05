
mod stream;

fn main() {
    let target = std::env::args().nth(1).expect("usage: pc-speaker <ip:port>");
    stream::stream(&target);
}

