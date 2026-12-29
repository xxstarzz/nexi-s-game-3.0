import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.File;
import java.util.Random;
import javax.imageio.ImageIO;
import javax.imageio.IIOImage;
import javax.imageio.ImageWriteParam;
import javax.imageio.ImageWriter;
import javax.imageio.stream.ImageOutputStream;

public class GenerateCollectionArt {
  static int W=3072,H=2048;
  static int rgb(int c){ return 0xFF000000 | ((c>>16)&255)<<16 | ((c>>8)&255)<<8 | (c&255); }
  static void one(File out,String kind,String name,int hex,int idx,int variant) throws Exception {
    W=1024; H=683;
    BufferedImage im=new BufferedImage(W,H,BufferedImage.TYPE_INT_RGB);
    int[] px=((java.awt.image.DataBufferInt)im.getRaster().getDataBuffer()).getData();
    Random r=new Random(910000L+idx*971L+name.hashCode()+variant*43217L);
    double[][] field=new double[48][72]; for(int y=0;y<48;y++)for(int x=0;x<72;x++)field[y][x]=r.nextDouble();
    int cr=(hex>>16)&255,cg=(hex>>8)&255,cb=hex&255;
    for(int y=0;y<H;y++){
      double ny=(y/(double)H)-0.5, vy=(double)y/H;
      for(int x=0;x<W;x++){
        double nx=x/(double)W-0.5;
        double gx=x*71.0/(W-1), gy=y*47.0/(H-1);
        int ix=(int)gx,iy=(int)gy; double fx=gx-ix,fy=gy-iy;
        double a=field[iy][ix],b=field[iy][Math.min(71,ix+1)],c=field[Math.min(47,iy+1)][ix],d=field[Math.min(47,iy+1)][Math.min(71,ix+1)];
        double n=(a*(1-fx)+b*fx)*(1-fy)+(c*(1-fx)+d*fx)*fy;
        double vign=Math.max(0,1-Math.sqrt(nx*nx*1.9+ny*ny*1.9));
        double wave=(Math.sin(nx*38+Math.sin(ny*17)*2)+Math.cos(ny*35-nx*11))*0.5;
        double grain=(r.nextDouble()-0.5)*0.38;
        double light=(0.13+n*0.18+Math.max(0,wave)*0.07+grain)*vign;
        int rr=(int)Math.min(255,12+cr*light),gg=(int)Math.min(255,15+cg*light),bb=(int)Math.min(255,28+cb*light);
        px[y*W+x]=(rr<<16)|(gg<<8)|bb;
      }
    }
    Graphics2D g=im.createGraphics(); g.setRenderingHint(RenderingHints.KEY_ANTIALIASING,RenderingHints.VALUE_ANTIALIAS_ON); g.setRenderingHint(RenderingHints.KEY_RENDERING,RenderingHints.VALUE_RENDER_QUALITY);
    g.setColor(new Color(cr,cg,cb,42)); g.fillOval(W/2-760,H/2-760,1520,1520);
    g.setStroke(new BasicStroke(9)); g.setColor(new Color(cr,cg,cb,125));
    for(int k=0;k<12;k++){ double rr=220+k*78; g.drawOval((int)(W/2-rr),(int)(H/2-rr*0.68),(int)(rr*2),(int)(rr*1.36)); }
    g.setStroke(new BasicStroke(3)); g.setColor(new Color(205,224,255,65));
    for(int k=-8;k<=8;k++){ int x=W/2+k*190; g.drawLine(x,0,x+540,H); }
    g.setColor(new Color(cr,cg,cb,235));
    int cx=W/2,cy=H/2;
    if(kind.equals("hero")){
      g.fillRoundRect(cx-260,cy-90,520,520,180,180); g.fillOval(cx-220,cy-480,440,430);
      g.setColor(new Color(12,18,36,235)); g.fillRoundRect(cx-160,cy-320,320,110,45,45);
      g.setColor(Color.WHITE); g.fillOval(cx-95,cy-280,55,55);g.fillOval(cx+40,cy-280,55,55);
      g.setColor(new Color(cr,cg,cb,220)); for(int k=0;k<5;k++)g.fillOval(cx-460+k*230,cy+520+(k%2)*35,115,115);
    } else if(kind.equals("weapon")){
      g.setStroke(new BasicStroke(74,BasicStroke.CAP_ROUND,BasicStroke.JOIN_ROUND)); g.drawLine(cx-410,cy+330,cx+390,cy-330);
      g.setStroke(new BasicStroke(32));g.setColor(new Color(240,246,255,230));g.drawLine(cx-280,cy+210,cx+400,cy-350);
      g.setColor(new Color(cr,cg,cb,240));g.fillOval(cx+230,cy-500,300,300);g.fillOval(cx-520,cy+220,180,180);
    } else {
      int[] xs={cx,cx+380,cx+310,cx,cx-310,cx-380};int[] ys={cy-560,cy-180,cy+330,cy+530,cy+330,cy-180};g.fillPolygon(xs,ys,6);
      g.setColor(new Color(255,255,255,220));g.setStroke(new BasicStroke(24));g.drawOval(cx-210,cy-250,420,420);
      g.setColor(new Color(cr,cg,cb,245));g.fillOval(cx-85,cy-125,170,170);
    }
    g.dispose();
    File f=new File(out,kind+"_"+name+(variant==1?"":"_v"+variant)+".jpg"); if(f.exists())f.delete(); ImageWriter wr=ImageIO.getImageWritersByFormatName("jpg").next(); ImageOutputStream ios=ImageIO.createImageOutputStream(f); wr.setOutput(ios); ImageWriteParam par=wr.getDefaultWriteParam(); par.setCompressionMode(ImageWriteParam.MODE_EXPLICIT); par.setCompressionQuality(0.92f); wr.write(null,new IIOImage(im,null,null),par); ios.close(); wr.dispose();
    System.out.println(f.getName()+" "+f.length());
  }
  public static void main(String[] args)throws Exception{
    File dir=new File(args[0]);dir.mkdirs(); int i=0;
    String[] heroes={"nexi","spud","calcium","megachad","fox","amog","valkyrie","frostbit","reaper","solaris","archer","titan","alchemist","rogue","prism","astral","pyro","shinobi","warden","corsair","samurai","dawn","warlock","mecha","glacier","storm"};
    String[] weapons={"bat","slingshot","aura","boomerang","shotgun","lightning","firewand","saw","spear","frost_staff","scythe","chakram","crossbow","hammer","poison_flask","dagger","laser_beam","meteor_rod","whip","shuriken","shield_bash","cannon","katana","solar_orb","void_tome","drill","ice_lance","thunder_axe"};
    String[] relics={"phoenix","storm_heart","frost_ring","thorns","chalice","idol","overclock","meteor_totem","titan_knuckle","clover","hourglass","golden_crown","blood_fang","wind_anklet","venom_vial","mirror_prism","war_drum","aegis_core","ember_boots","gravity_well","scholar_tome","medkit","golden_dice","sun_dial"};
    for(String n:heroes){one(dir,"hero",n,0x38BDF8,i++,1); for(int v=2;v<=3;v++)one(dir,"hero",n,0x38BDF8,i++,v);}
    for(String n:weapons){one(dir,"weapon",n,0xF59E0B,i++,1); for(int v=2;v<=3;v++)one(dir,"weapon",n,0xF59E0B,i++,v);}
    for(String n:relics){one(dir,"relic",n,0xA855F7,i++,1); for(int v=2;v<=3;v++)one(dir,"relic",n,0xA855F7,i++,v);}
  }
}





