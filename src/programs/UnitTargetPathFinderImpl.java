package programs;

import com.battle.heroes.army.Unit;
import com.battle.heroes.army.programs.Edge;
import com.battle.heroes.army.programs.UnitTargetPathFinder;

import java.util.*;

public class UnitTargetPathFinderImpl implements UnitTargetPathFinder {
    private Edge edgeAttackUnit;
    private Edge edgeTargetUnit;

    @Override
    public List<Edge> getTargetPath(Unit attackUnit, Unit targetUnit, List<Unit> existingUnitList) {
        edgeAttackUnit = new Edge(attackUnit.getxCoordinate(), attackUnit.getyCoordinate());
        edgeTargetUnit = new Edge(targetUnit.getxCoordinate(), targetUnit.getyCoordinate());

        LinkedList<Edge> queue = new LinkedList<Edge>(List.of(edgeAttackUnit));

        Edge[][] cameFromList = initCameFromList();
        boolean[][] blockedList = initBlockedList(existingUnitList);

        while(!queue.isEmpty()) {
            Edge currentEdge = queue.removeFirst();

            List<Edge> neighborEdges = getNeighborEdges(currentEdge.getX(), currentEdge.getY());

            for(Edge edge : neighborEdges) {
                int currCorX = edge.getX();
                int currCorY = edge.getY();

                if(isOutside(currCorX, currCorY)) continue;
                if(blockedList[currCorY][currCorX]) continue;
                if(!Objects.isNull(cameFromList[currCorY][currCorX])) continue;


                cameFromList[currCorY][currCorX] = currentEdge;
                queue.add(edge);

                if(edge.getX() == edgeTargetUnit.getX() && edge.getY() == edgeTargetUnit.getY()) {
                    List<Edge> path = new LinkedList<Edge>();
                    Edge current = edge;

                    while (true) {
                        path.add(current);
                        Edge parent = cameFromList[current.getY()][current.getX()];

                        if(parent.getX() == current.getX() && parent.getY() == current.getY()) {
                            break;
                        }

                        current = parent;
                    }

                    Collections.reverse(path);

                    return path;
                }
            }
        }

        return new ArrayList<>();
    }

    private List<Edge> getNeighborEdges(int x, int y) {
        List<Edge> neighborEdges = new LinkedList<Edge>();

        for(int setX = -1; setX <= 1; setX++) {
            for(int setY = -1; setY <= 1; setY++) {
                if(setY == 0 && setX == 0) continue;

                neighborEdges.add(new Edge(x + setX, y + setY));
            }
        }

        return neighborEdges;
    }

    private Edge[][] initCameFromList() {
        Edge[][] visitedList = new Edge[HEIGHT][WIGHT];

        visitedList[edgeAttackUnit.getY()][edgeAttackUnit.getX()] = edgeAttackUnit;

        return visitedList;
    }

    private boolean[][] initBlockedList(List<Unit> units) {
        boolean[][] blockedList = new boolean[HEIGHT][WIGHT];

        for (Unit unit : units) {
            if (!unit.isAlive()) continue;

            int x = unit.getxCoordinate();
            int y = unit.getyCoordinate();

            blockedList[y][x] = true;
        }

        blockedList[edgeTargetUnit.getY()][edgeTargetUnit.getX()] = false;
        blockedList[edgeAttackUnit.getY()][edgeAttackUnit.getX()] = false;

        return blockedList;
    }

     private boolean isOutside(int x, int y) {
        return x < 0 || x >= WIGHT || y < 0 || y >= HEIGHT;
    }

    private static final int HEIGHT = 21;
    private static  final int WIGHT = 27;
}
