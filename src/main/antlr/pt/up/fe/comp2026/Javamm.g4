grammar Javamm;

@header {
    package pt.up.fe.comp2026;
}

VOID: 'void';
CLASS : 'class' ;
INT : 'int' ;
BOOL: 'boolean';
STATIC : 'static' ;
RETURN : 'return' ;
PACKAGE: 'package';
IMPORT: 'import';
PUBLIC: 'public';
PRIVATE: 'private';
PROTECTED: 'protected';
EXTENDS: 'extends';

BOOLEAN : ('true'|'false') ;
INTEGER : '0' | '-'?[1-9][0-9]* ;
ID : [a-zA-Z_$]+[a-zA-Z0-9_$]* ;

WS : [ \t\n\r\f]+ -> skip ;

SINGLE_COMMENT: '//' ~[\r\n]*-> skip;
BLOCK_COMMENT : '/*' .*? '*/' -> skip;

program
    : packageDecl importDecl* classNode=classDecl EOF
    ;

importDecl:
    IMPORT importPath += ID ('.' importPath +=ID)* ';'
;

//package is mandatory
packageDecl
    : PACKAGE path += ID ('.' path +=ID)* ';'
    ;

classDecl
    : CLASS name=ID (EXTENDS extending = ID)?
        '{'
            varDecl*
            methodDecl*
        '}'
    ;

varDecl
    : typeNode = type name=ID ';'
    ;

param
    : typeNode = type name=ID
;


type
    : name = INT (isArray='[' ']')?
    | name = BOOL (isArray='[' ']')?
    | name = VOID
    | name = ID (isArray='[' ']')?
;

visibility
    : name = PUBLIC
    | name = PRIVATE
    | name = PROTECTED
;

methodDecl locals[boolean isStatic=false]
    : visibility? (STATIC {$isStatic=true;})?
        returntype= type name=ID
        '(' (param (',' param)*)? ')'
        '{' varDecl* stmt* '}'
    ;

stmt
    : '{'(stmt)* '}' #WrapStmt //
    | 'if' '(' condition = expr ')' stmt ('else' stmt)? #IfStmt //
    | 'while' '(' condition = expr ')' stmt #WhileStmt
    | expr ';' #ExpressionStmt //
    | var = ID '=' expr ';' #AssignStmt //
    | arr = ID '[' expr ']' '=' expr ';' #ArrayAssignStmt
    | RETURN expr? ';' #ReturnStmt //
    ;

expr
    : expr op= '*' expr #BinaryExpr //
    | expr op= '/' expr #BinaryExpr //
    | expr op= '+' expr #BinaryExpr //
    | expr op= '-' expr #BinaryExpr //
    | expr op= '<' expr #BinaryExpr //
    | expr op= '>' expr #BinaryExpr //
    | expr op= '==' expr #BinaryExpr //
    | expr op= '&&' expr #BinaryExpr //
    | expr op= '||' expr #BinaryExpr //
    | expr '[' expr ']' #ArrayExpr //
    | expr '.length' #LengthExpr //
    | expr '.' ID #FieldAccExpr //
    | expr '.' ID '(' (expr (',' expr)*)? ')' #MethodExpr //
    | 'new' typeNode = type '[' expr ']' #NewArrayExpr //
    | 'new' object = ID '(' ')' #NewObjectExpr //
    | '!' expr #NegationExpr
    | '(' expr ')' #WrapExpr
    | value=INTEGER #IntegerLiteral //
    | value=BOOLEAN #BooleanLiteral
    | 'this' #ThisExpr //Might become a literal at the top, not sure
    | name=ID #VarRefExpr //
    ;


