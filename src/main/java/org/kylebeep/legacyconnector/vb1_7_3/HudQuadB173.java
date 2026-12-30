package org.kylebeep.legacyconnector.vb1_7_3;

import java.util.List;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/** The four corners of a HUD quad as Beta's OpenGL placed them, and which of the game's shaders draws it; no graphics here. */
public final class HudQuadB173 {
    private HudQuadB173(){}
    public record Corner(float x,float y,float z,float u,float v,int argb){}
    /** {@code CUTOUT} leaves out what is below a tenth of the alpha, Beta's usual alpha test; {@code TEXTURED} only what is wholly clear. */
    public enum Shader{COLOR,TEXTURED,CUTOUT}

    /**
     * @param color the current colour, which a vertex without one of its own (white) has
     * @param flat drawing over a window, whose own layers decide the depth
     */
    public static Corner[] corners(List<RendererContextB173.Vertex> vertices,Matrix4f matrix,Matrix4f textureMatrix,int color,float sx,float sy,boolean flat){
        var out=new Corner[vertices.size()];
        for(int i=0;i<out.length;i++){
            var vertex=vertices.get(i);
            var p=matrix.transformPosition(new Vector3f((float)vertex.x(),(float)vertex.y(),(float)vertex.z()));
            var t=textureMatrix.transformPosition(new Vector3f((float)vertex.u(),(float)vertex.v(),0));
            out[i]=new Corner(p.x*sx,p.y*sy,flat?0:p.z,t.x,t.y,vertex.argb()==-1?color:vertex.argb());
        }
        return out;
    }

    public static Shader shader(RendererContextB173.Style style){
        if(!style.texture2d())return Shader.COLOR;
        return style.alphaTest()&&(style.alphaFunc()==516||style.alphaFunc()==518)&&style.alphaRef()>=.05F?Shader.CUTOUT:Shader.TEXTURED;
    }
}
