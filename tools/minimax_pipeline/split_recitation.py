#!/usr/bin/env python3
"""Pecahkan bacaan berterusan MiniMax (dengan tag jeda <#x#>) kepada klip per item.
Penggunaan: python3 split_recitation.py input.mp3 out_dir prefix item1 item2 ...
Output: out_dir/prefix_<item>.wav (16k mono, trimmed, padded 60ms) + map.json
"""
import sys, subprocess, wave, json, os
import numpy as np

def load_wav16(path):
    tmp = path + '._16k.wav'
    subprocess.run(['ffmpeg','-y','-v','error','-i',path,'-ar','16000','-ac','1',tmp],check=True)
    w = wave.open(tmp,'rb')
    n = w.getnframes()
    x = np.frombuffer(w.readframes(n), dtype=np.int16).copy()
    w.close(); os.unlink(tmp)
    return x, 16000

def speech_segments(x, fr, thr_db=-35, merge_gap=0.12, min_len=0.1):
    win = int(fr*0.02)
    m = len(x)//win
    xf = x[:m*win].astype(np.float32)/32768.0
    r = np.sqrt((xf.reshape(m,win)**2).mean(axis=1))
    db = 20*np.log10(r+1e-8)
    t = np.arange(m)*0.02
    speech = db > thr_db
    segs=[]; i=0
    while i<m:
        if speech[i]:
            j=i
            while j<m and speech[j]: j+=1
            segs.append([t[i], t[min(j,m-1)]])
            i=j
        else: i+=1
    merged=[]
    for s in segs:
        if merged and s[0]-merged[-1][1] < merge_gap:
            merged[-1][1]=s[1]
        else:
            merged.append(list(s))
    return [s for s in merged if s[1]-s[0] >= min_len]

def main():
    inp, outdir, prefix = sys.argv[1], sys.argv[2], sys.argv[3]
    items = sys.argv[4:]
    os.makedirs(outdir, exist_ok=True)
    x, fr = load_wav16(inp)
    segs = speech_segments(x, fr)
    if len(segs) != len(items):
        print(f'WALAU: {len(segs)} segmen != {len(items)} item', file=sys.stderr)
    pad = 0.06
    out_map={}
    for idx, item in enumerate(items):
        if idx >= len(segs): break
        a, b = segs[idx]
        a = max(0.0, a-pad); b = min(len(x)/fr, b+pad)
        seg = x[int(a*fr):int(b*fr)]
        outp = os.path.join(outdir, f'{prefix}_{item}.wav')
        w = wave.open(outp,'wb')
        w.setnchannels(1); w.setsampwidth(2); w.setframerate(fr)
        w.writeframes(seg.tobytes()); w.close()
        out_map[item] = {'file': outp, 'start': round(a,3), 'end': round(b,3), 'dur': round(b-a,3)}
    with open(os.path.join(outdir, f'{prefix}_map.json'),'w') as f:
        json.dump(out_map, f, indent=1, ensure_ascii=False)
    print(json.dumps({'items': len(items), 'segments': len(segs), 'written': len(out_map)}))

if __name__ == '__main__':
    main()
