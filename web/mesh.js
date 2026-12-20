const ctx=document.querySelector('canvas').getContext('2d');
for(let i=0;i<112;i++){
 const t=i*Math.PI/56;ctx.beginPath();
 for(let j=0;j<=64;j++){
 const a=j*Math.PI/32,r=166+67*Math.cos(a)+25*Math.sin(3*t),x=r*Math.cos(t),y=r*Math.sin(t),z=70*Math.sin(a)+55*Math.cos(3*t);
 ctx.lineTo(310+x*.88+y*.46,240-x*.4+y*.63+z*.8)
 }
 ctx.strokeStyle='hsla('+(147+23*Math.cos(t))+',100%,67%,'+(.56+.34*Math.cos(t))+')';ctx.lineWidth=1.6;ctx.stroke()
}
