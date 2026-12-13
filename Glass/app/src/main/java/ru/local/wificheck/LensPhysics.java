package ru.local.wificheck;

// Position in tab widths. A damped spring moves the lens and a second one restores its shape.
final class LensPhysics {
    float x,v,strain,rate,target;
    void snap(float to){x=target=to;v=rate=strain=0;}
    void aim(float to){target=to;}
    void tick(float elapsed,boolean held){
        float remaining=Math.min(.05f,elapsed);
        while(remaining>0){
            float dt=Math.min(.004f,remaining);
            remaining-=dt;
            float force=(target-x)*(held?2400:485)-v*(held?85:34);
            v+=force*dt;x+=v*dt;
            float stress=Math.min(.54f,Math.abs(v)*.033f+Math.abs(force)*.00014f);
            rate+=((stress-strain)*490-rate*24)*dt;strain+=rate*dt;
        }
    }
    boolean moving(){
        return Math.abs(x-target)>.0005 || Math.abs(v)>.006 || Math.abs(rate)>.006 || Math.abs(strain)>.001;
    }
    // Radial displacement for a convex interface, refractive index 1.46.
    static float bend(float r){
        if(r<=0||r>=1)return 0;
        double incident=Math.asin(.94*r);
        double refracted=Math.asin(Math.sin(incident)/1.46);
        return (float)(.56*(1-r*r)*Math.tan(incident-refracted)/r);
    }
}
