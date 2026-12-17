package gtnharch.neoforge.bg2;

import gtnharch.ShapeData;

/** Put on Building Gadgets' StatePos (a block state and where it goes): the data of the shape that belongs there. */
public interface ShapeCarrier {
   ShapeData gtnharch$shape();

   void gtnharch$shape(ShapeData data);
}
