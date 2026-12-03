"""Render original LabsWill geometry; no third-party logos or image services.

Pillow is a development-only dependency. Generated Android assets are committed.
"""
from pathlib import Path
from PIL import Image, ImageDraw, ImageFont

ROOT = Path(__file__).resolve().parents[1]
L = [(210,265),(300,265),(300,665),(410,665),(410,755),(210,755)]
W = [(365,265),(455,265),(515,585),(575,365),(655,365),(715,585),(775,265),(865,265),(760,755),(670,755),(615,555),(560,755),(470,755)]


def mark(size=1024):
    image=Image.new('RGB',(size,size))
    draw=ImageDraw.Draw(image)
    for y in range(size):
        t=y/max(1,size-1)
        draw.line((0,y,size,y),fill=(int(21-12*t),int(27-15*t),int(45-23*t)))
    # Geometric monogram fits within the adaptive icon safe area.
    for polygon,color in [(L,'#F12C4B'),(W,'#F6F7FB')]:
        draw.polygon([((x-537.5)*.86*size/1024+size/2,(y-510)*.86*size/1024+size/2) for x,y in polygon],fill=color)
    return image


def main():
    target=ROOT/'patches'
    icon=mark()
    for file,size in [('ic_launcher.jpg',192),('ic_launcher_fg.jpg',512)]:
        icon.resize((size,size),Image.Resampling.LANCZOS).save(target/file,quality=96)
    banner=Image.new('RGB',(1280,720),'#0D111C')
    banner.paste(icon.resize((440,440),Image.Resampling.LANCZOS),(64,140))
    draw=ImageDraw.Draw(banner)
    fontdir=Path('C:/Windows/Fonts')
    def font(size,bold=False):
        candidates=[fontdir/('segoeuib.ttf' if bold else 'segoeui.ttf'),Path('/usr/share/fonts/truetype/dejavu/DejaVuSans.ttf')]
        return ImageFont.truetype(str(next(path for path in candidates if path.is_file())),size)
    draw.text((520,258),'LabsWill',font=font(92,True),fill='#F6F7FB')
    draw.text((526,376),'LAUNCHER',font=font(41),fill='#F12C4B',stroke_width=0)
    draw.text((526,461),'Sua TV. Seu espaço.',font=font(25),fill='#B6BECE')
    banner.save(target/'banner.jpg',quality=95)
    assets=ROOT/'assets';assets.mkdir(exist_ok=True)
    paths=''.join('<polygon points="'+' '.join(f'{x},{y}' for x,y in poly)+'" fill="'+color+'"/>' for poly,color in [(L,'#F12C4B'),(W,'#F6F7FB')])
    (assets/'labswill-mark.svg').write_text('<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 1024 1024"><rect width="1024" height="1024" rx="180" fill="#101725"/><g transform="translate(512 512) scale(.86) translate(-537.5 -510)">'+paths+'</g></svg>\n',encoding='utf-8')
    print('Original LabsWill launcher icon, adaptive foreground and TV banner generated.')


if __name__=='__main__':
    main()
